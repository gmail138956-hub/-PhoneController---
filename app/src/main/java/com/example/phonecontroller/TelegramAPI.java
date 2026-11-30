package com.example.phonecontroller;

import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.UUID;

public class TelegramAPI {
    private static final String TAG = "TelegramAPI";
    private static final String BASE_URL = "https://api.telegram.org/bot";
    private final String token;

    public TelegramAPI(String token) {
        this.token = token;
        System.setProperty("http.keepAlive", "true");
        System.setProperty("http.maxConnections", "10");
    }

    private String apiUrl(String method) {
        return BASE_URL + token + "/" + method;
    }

    // ══════ جلب التحديثات (Long Polling) ══════
    public JSONArray getUpdates(long offset) {
        try {
            String urlStr = apiUrl("getUpdates") + "?offset=" + offset + "&timeout=10";
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Connection", "Keep-Alive");

            String response = readResponse(conn);
            conn.disconnect();

            if (response != null) {
                JSONObject json = new JSONObject(response);
                if (json.getBoolean("ok")) {
                    return json.getJSONArray("result");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "getUpdates error: " + e.getMessage());
        }
        return new JSONArray();
    }

    // ══════ إرسال رسالة نصية ══════
    public void sendMessage(long chatId, String text) {
        sendMessage(chatId, text, null);
    }

    public void sendMessage(long chatId, String text, String parseMode) {
        sendMessage(chatId, text, parseMode, null);
    }

    public void sendMessage(long chatId, String text, String parseMode, JSONObject replyMarkup) {
        try {
            String urlStr = apiUrl("sendMessage");
            String params = "chat_id=" + chatId + "&text=" + URLEncoder.encode(text, "UTF-8");
            if (parseMode != null) {
                params += "&parse_mode=" + parseMode;
            }
            if (replyMarkup != null) {
                params += "&reply_markup=" + URLEncoder.encode(replyMarkup.toString(), "UTF-8");
            }

            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Connection", "Keep-Alive");
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            OutputStream os = conn.getOutputStream();
            os.write(params.getBytes("UTF-8"));
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            // إذا فشل Markdown، نرسل بدون تنسيق
            if (code != 200 && parseMode != null) {
                conn.disconnect();
                sendMessage(chatId, text, null, replyMarkup);
                return;
            }
            conn.disconnect();
        } catch (Exception e) {
            Log.e(TAG, "sendMessage error: " + e.getMessage());
        }
    }

    // ══════ الرد على ضغطات الأزرار التفاعلية ══════
    public void answerCallbackQuery(String callbackQueryId, String text) {
        try {
            String urlStr = apiUrl("answerCallbackQuery");
            String params = "callback_query_id=" + URLEncoder.encode(callbackQueryId, "UTF-8");
            if (text != null) {
                params += "&text=" + URLEncoder.encode(text, "UTF-8");
            }
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Connection", "Keep-Alive");
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            OutputStream os = conn.getOutputStream();
            os.write(params.getBytes("UTF-8"));
            os.flush();
            os.close();
            conn.getResponseCode();
            conn.disconnect();
        } catch (Exception e) {
            Log.e(TAG, "answerCallback error: " + e.getMessage());
        }
    }

    // ══════ إرسال موقع جغرافي ══════
    public void sendLocation(long chatId, double lat, double lon) {
        try {
            String urlStr = apiUrl("sendLocation");
            String params = "chat_id=" + chatId + "&latitude=" + lat + "&longitude=" + lon;

            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Connection", "Keep-Alive");
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            OutputStream os = conn.getOutputStream();
            os.write(params.getBytes("UTF-8"));
            os.flush();
            os.close();
            conn.getResponseCode();
            conn.disconnect();
        } catch (Exception e) {
            Log.e(TAG, "sendLocation error: " + e.getMessage());
        }
    }

    // ══════ إرسال صورة ══════
    public void sendPhoto(long chatId, File photo, String caption) {
        sendFile(chatId, photo, caption, "sendPhoto", "photo");
    }

    // ══════ إرسال ملف صوتي ══════
    public void sendAudio(long chatId, File audio, String caption) {
        sendFile(chatId, audio, caption, "sendAudio", "audio");
    }

    // ══════ إرسال فيديو ══════
    public void sendVideo(long chatId, File video, String caption) {
        sendFile(chatId, video, caption, "sendVideo", "video");
    }

    // ══════ إرسال مستند / ملف ══════
    public void sendDocument(long chatId, File doc, String caption) {
        sendFile(chatId, doc, caption, "sendDocument", "document");
    }

    // ══════ رفع ملف عبر Multipart ══════
    private void sendFile(long chatId, File file, String caption, String method, String fieldName) {
        String boundary = UUID.randomUUID().toString();
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl(method)).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

            OutputStream os = conn.getOutputStream();
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(os, "UTF-8"), true);

            // chat_id
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"chat_id\"\r\n\r\n");
            writer.append(String.valueOf(chatId)).append("\r\n");

            // caption
            if (caption != null) {
                writer.append("--").append(boundary).append("\r\n");
                writer.append("Content-Disposition: form-data; name=\"caption\"\r\n\r\n");
                writer.append(caption).append("\r\n");
            }

            // الملف
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"").append(fieldName)
                    .append("\"; filename=\"").append(file.getName()).append("\"\r\n");
            writer.append("Content-Type: application/octet-stream\r\n\r\n");
            writer.flush();

            FileInputStream fis = new FileInputStream(file);
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
            fis.close();
            os.flush();

            writer.append("\r\n--").append(boundary).append("--\r\n");
            writer.flush();
            writer.close();

            conn.getResponseCode();
            conn.disconnect();
        } catch (Exception e) {
            Log.e(TAG, "sendFile error: " + e.getMessage());
        }
    }

    // ══════ قراءة الاستجابة ══════
    private String readResponse(HttpURLConnection conn) {
        try {
            InputStream is;
            if (conn.getResponseCode() >= 400) {
                is = conn.getErrorStream();
            } else {
                is = conn.getInputStream();
            }
            if (is == null) return null;

            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
