package com.example.phonecontroller;

import android.content.Context;
import android.graphics.ImageFormat;
import android.hardware.camera2.*;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import androidx.annotation.NonNull;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Collections;

public class LiveStreamServer {
    private static final String TAG = "LiveStreamServer";
    private final Context context;
    private ServerSocket serverSocket;
    private volatile boolean isStreaming = false;
    private CameraDevice cameraDevice;
    private HandlerThread camThread;
    private byte[] latestFrame;
    private final Object frameLock = new Object();

    public LiveStreamServer(Context context) {
        this.context = context;
    }

    public boolean isRunning() {
        return isStreaming;
    }

    @SuppressWarnings("MissingPermission")
    public void startStream(int port, boolean useFrontCamera) {
        if (isStreaming) return;
        isStreaming = true;

        // 1. تشغيل الكاميرا لالتقاط إطارات JPEG مستمرة
        startCameraCapture(useFrontCamera);

        // 2. تشغيل خادم HTTP MJPEG
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                while (isStreaming) {
                    Socket client = serverSocket.accept();
                    new Thread(() -> handleClient(client)).start();
                }
            } catch (Exception e) {
                Log.e(TAG, "Server stopped: " + e.getMessage());
            }
        }).start();
    }

    private void handleClient(Socket client) {
        try {
            OutputStream out = client.getOutputStream();
            String header = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: multipart/x-mixed-replace; boundary=--frame\r\n" +
                    "Cache-Control: no-cache\r\n" +
                    "Connection: close\r\n\r\n";
            out.write(header.getBytes());

            while (isStreaming && !client.isClosed()) {
                byte[] frame;
                synchronized (frameLock) {
                    frame = latestFrame;
                }
                if (frame != null) {
                    String partHeader = "--frame\r\nContent-Type: image/jpeg\r\nContent-Length: " + frame.length + "\r\n\r\n";
                    out.write(partHeader.getBytes());
                    out.write(frame);
                    out.write("\r\n".getBytes());
                    out.flush();
                }
                Thread.sleep(100); // ~10 FPS لبث سريع وسلس
            }
        } catch (Exception ignored) {
        } finally {
            try { client.close(); } catch (Exception ignored) {}
        }
    }

    @SuppressWarnings("MissingPermission")
    private void startCameraCapture(boolean useFront) {
        try {
            camThread = new HandlerThread("StreamCam");
            camThread.start();
            Handler handler = new Handler(camThread.getLooper());

            CameraManager cm = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            int facing = useFront ? CameraCharacteristics.LENS_FACING_FRONT : CameraCharacteristics.LENS_FACING_BACK;
            String cameraId = null;
            for (String id : cm.getCameraIdList()) {
                Integer f = cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
                if (f != null && f == facing) { cameraId = id; break; }
            }
            if (cameraId == null) cameraId = cm.getCameraIdList()[0];

            ImageReader reader = ImageReader.newInstance(640, 480, ImageFormat.JPEG, 2);
            reader.setOnImageAvailableListener(r -> {
                Image img = null;
                try {
                    img = r.acquireLatestImage();
                    if (img != null) {
                        ByteBuffer buf = img.getPlanes()[0].getBuffer();
                        byte[] bytes = new byte[buf.remaining()];
                        buf.get(bytes);
                        synchronized (frameLock) {
                            latestFrame = bytes;
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (img != null) img.close();
                }
            }, handler);

            cm.openCamera(cameraId, new CameraDevice.StateCallback() {
                @Override public void onOpened(@NonNull CameraDevice camera) {
                    cameraDevice = camera;
                    try {
                        CaptureRequest.Builder b = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                        b.addTarget(reader.getSurface());
                        camera.createCaptureSession(Collections.singletonList(reader.getSurface()),
                            new CameraCaptureSession.StateCallback() {
                                @Override public void onConfigured(@NonNull CameraCaptureSession session) {
                                    try { session.setRepeatingRequest(b.build(), null, handler); } catch (Exception ignored) {}
                                }
                                @Override public void onConfigureFailed(@NonNull CameraCaptureSession s) {}
                            }, handler);
                    } catch (Exception ignored) {}
                }
                @Override public void onDisconnected(@NonNull CameraDevice c) { c.close(); }
                @Override public void onError(@NonNull CameraDevice c, int err) { c.close(); }
            }, handler);
        } catch (Exception e) {
            Log.e(TAG, "Stream camera err: " + e.getMessage());
        }
    }

    public void stopStream() {
        isStreaming = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
        try { if (cameraDevice != null) cameraDevice.close(); } catch (Exception ignored) {}
        try { if (camThread != null) camThread.quitSafely(); } catch (Exception ignored) {}
        latestFrame = null;
    }
}
