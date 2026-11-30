package com.example.phonecontroller;

import android.util.Log;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;

public class CloudUploader {
    private static final String TAG = "CloudUploader";

    /**
     * يرفع الملف إلى خدمة Catbox.moe المجانية ويعيد رابط التحميل المباشر
     */
    public static String uploadFile(File file) {
        String boundary = UUID.randomUUID().toString();
        try {
            URL url = new URL("https://catbox.moe/user/api.php");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(120000);
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            conn.setRequestProperty("User-Agent", "PhoneController/3.0");

            OutputStream os = conn.getOutputStream();
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(os, "UTF-8"), true);

            // reqtype = fileupload
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"reqtype\"\r\n\r\n");
            writer.append("fileupload\r\n");

            // fileToUpload
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"fileToUpload\"; filename=\"")
                  .append(file.getName()).append("\"\r\n");
            writer.append("Content-Type: application/octet-stream\r\n\r\n");
            writer.flush();

            FileInputStream fis = new FileInputStream(file);
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
            fis.close();
            os.flush();

            writer.append("\r\n--").append(boundary).append("--\r\n");
            writer.flush();
            writer.close();

            int status = conn.getResponseCode();
            if (status == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String link = br.readLine();
                br.close();
                conn.disconnect();
                if (link != null && link.startsWith("http")) {
                    return link.trim();
                }
            }
            conn.disconnect();
        } catch (Exception e) {
            Log.e(TAG, "Cloud upload failed: " + e.getMessage());
        }
        return null;
    }
}
