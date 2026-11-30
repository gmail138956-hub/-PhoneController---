package com.example.phonecontroller;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedList;
import java.util.Locale;

public class AppNotificationListener extends NotificationListenerService {
    private static final int MAX_NOTIFICATIONS = 25;
    private static final LinkedList<String> recentNotifications = new LinkedList<>();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String pkg = sbn.getPackageName();
        if (pkg.equals(getPackageName()) || pkg.equals("android")) return;

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;

        Bundle extras = notification.extras;
        String title = extras.getString(Notification.EXTRA_TITLE, "");
        CharSequence textSeq = extras.getCharSequence(Notification.EXTRA_TEXT);
        String text = textSeq != null ? textSeq.toString() : "";

        if (title.isEmpty() && text.isEmpty()) return;

        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        String entry = "🔔 [" + time + "] (" + pkg + ")\n📌 " + title + "\n💬 " + text;

        synchronized (recentNotifications) {
            recentNotifications.addFirst(entry);
            if (recentNotifications.size() > MAX_NOTIFICATIONS) {
                recentNotifications.removeLast();
            }
        }
    }

    public static String getRecentNotifications() {
        synchronized (recentNotifications) {
            if (recentNotifications.isEmpty()) {
                return "ℹ️ لا توجد إشعارات مسجلة حتى الآن.\n(تأكد من تفعيل صلاحية الوصول للإشعارات من الإعدادات)";
            }
            StringBuilder sb = new StringBuilder("🔔 آخر الإشعارات المسجلة (" + recentNotifications.size() + "):\n\n");
            for (String n : recentNotifications) {
                sb.append(n).append("\n──────────────\n");
            }
            return sb.toString();
        }
    }

    public static void clearNotifications() {
        synchronized (recentNotifications) {
            recentNotifications.clear();
        }
    }
}
