package com.example.phonecontroller;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import org.json.JSONArray;
import org.json.JSONObject;

public class BotService extends Service {
    private static final String TAG = "BotService";
    private static final String CHANNEL_ID = "BotServiceChannel";

    // ═══════ ضع التوكن والمعرّف هنا ═══════
   private static final String BOT_TOKEN = "8208504608:AAGNDJvNvSur6KWCelLNV4n6IrxeqYTAIaY";
    private static final long YOUR_USER_ID = 6903523886L;
    // ════════════════════════════════════════

    private Thread pollingThread;
    private boolean isRunning = false;
    private TelegramAPI api;
    private PhoneCommands commands;
    private SecurityGuardian guardian;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        api = new TelegramAPI(BOT_TOKEN);
        guardian = new SecurityGuardian(this, api, YOUR_USER_ID);
        commands = new PhoneCommands(this, api, guardian);
        guardian.startMonitoring();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Phone Controller Bot")
                .setContentText("البوت يعمل في الخلفية ويستقبل الأوامر...")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();

        startForeground(1, notification);

        if (pollingThread == null || !pollingThread.isAlive()) {
            isRunning = true;
            new Thread(() -> api.sendMessage(YOUR_USER_ID, "🟢 الهاتف متصل الآن! البوت يعمل في الخلفية.\nأرسل /panel لعرض لوحة التحكم.")).start();
            pollingThread = new Thread(this::pollUpdates);
            pollingThread.start();
        }

        return START_STICKY;
    }

    private void pollUpdates() {
        long offset = 0;
        Log.i(TAG, "بدء الاستماع للأوامر...");

        while (isRunning) {
            try {
                JSONArray updates = api.getUpdates(offset);

                for (int i = 0; i < updates.length(); i++) {
                    JSONObject update = updates.getJSONObject(i);
                    offset = update.getLong("update_id") + 1;

                    // 1. معالجة ضغطات الأزرار التفاعلية (Inline Keyboard Callbacks)
                    if (update.has("callback_query")) {
                        JSONObject cb = update.getJSONObject("callback_query");
                        String cbId = cb.getString("id");
                        long userId = cb.getJSONObject("from").getLong("id");
                        long chatId = cb.getJSONObject("message").getJSONObject("chat").getLong("id");
                        String data = cb.getString("data");

                        if (userId != YOUR_USER_ID) {
                            api.answerCallbackQuery(cbId, "⛔ غير مصرح لك");
                            continue;
                        }
                        api.answerCallbackQuery(cbId, "⚡ جاري التنفيذ...");

                        final String cmdData = data;
                        final long cId = chatId;
                        new Thread(() -> {
                            if (cmdData.contains(" ")) {
                                int idx = cmdData.indexOf(' ');
                                commands.handleCommand(cId, cmdData.substring(0, idx), cmdData.substring(idx + 1));
                            } else {
                                commands.handleCommand(cId, cmdData, "");
                            }
                        }).start();
                        continue;
                    }

                    // 2. معالجة الرسائل النصية العادية
                    if (!update.has("message")) continue;
                    JSONObject message = update.getJSONObject("message");

                    if (!message.has("text")) continue;
                    if (!message.has("from")) continue;

                    long userId = message.getJSONObject("from").getLong("id");
                    long chatId = message.getJSONObject("chat").getLong("id");
                    String text = message.getString("text").trim();

                    // التحقق من الصلاحية
                    if (userId != YOUR_USER_ID) {
                        api.sendMessage(chatId, "⛔ غير مصرح لك");
                        continue;
                    }

                    // تقسيم الأمر والمعاملات
                    String command, args;
                    if (text.contains(" ")) {
                        int spaceIdx = text.indexOf(' ');
                        command = text.substring(0, spaceIdx).toLowerCase();
                        args = text.substring(spaceIdx + 1).trim();
                    } else {
                        command = text.toLowerCase();
                        args = "";
                    }

                    // إزالة @bot_username إذا كان موجوداً
                    if (command.contains("@")) {
                        command = command.substring(0, command.indexOf('@'));
                    }

                    Log.i(TAG, "أمر من المستخدم: " + command + " | args: " + args);

                    // تنفيذ الأمر في Thread منفصل لعدم حجب الـ Polling
                    final String cmd = command;
                    final String cmdArgs = args;
                    final long cId = chatId;
                    new Thread(() -> commands.handleCommand(cId, cmd, cmdArgs)).start();
                }
            } catch (Exception e) {
                Log.e(TAG, "خطأ في polling: " + e.getMessage());
                try { Thread.sleep(3000); } catch (InterruptedException ignored) { break; }
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (guardian != null) guardian.stopMonitoring();
        if (commands != null) commands.cleanup();
        if (pollingThread != null) pollingThread.interrupt();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Phone Controller Service", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
