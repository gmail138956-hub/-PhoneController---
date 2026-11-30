package com.example.phonecontroller;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

public class SecurityGuardian {
    private final Context context;
    private final TelegramAPI api;
    private final long ownerChatId;
    private BroadcastReceiver systemReceiver;
    private boolean lowBatteryAlerted = false;
    private boolean screenAlertsEnabled = false;

    public SecurityGuardian(Context context, TelegramAPI api, long ownerChatId) {
        this.context = context;
        this.api = api;
        this.ownerChatId = ownerChatId;
    }

    public void setScreenAlerts(boolean enabled) {
        this.screenAlertsEnabled = enabled;
    }

    public boolean isScreenAlertsEnabled() {
        return screenAlertsEnabled;
    }

    public void startMonitoring() {
        systemReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                String action = intent.getAction();
                if (action == null) return;

                if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                    int pct = (int) (level * 100.0 / scale);
                    int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                    boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING;

                    if (pct <= 15 && !charging && !lowBatteryAlerted) {
                        lowBatteryAlerted = true;
                        new Thread(() -> api.sendMessage(ownerChatId,
                                "🪫 تنبيه طارئ: بطارية الهاتف وصلت إلى " + pct + "%!\nأرسل /location لحفظ آخر موقع قبل إغلاق الجهاز.")).start();
                    } else if (pct > 25) {
                        lowBatteryAlerted = false;
                    }
                } else if (Intent.ACTION_USER_PRESENT.equals(action) && screenAlertsEnabled) {
                    new Thread(() -> api.sendMessage(ownerChatId,
                            "🔓 تنبيه أمان: تم فتح قفل شاشة الهاتف الآن!")).start();
                } else if (Intent.ACTION_POWER_CONNECTED.equals(action)) {
                    if (screenAlertsEnabled) {
                        new Thread(() -> api.sendMessage(ownerChatId, "⚡ تم توصيل الهاتف بالشاحن.")).start();
                    }
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        context.registerReceiver(systemReceiver, filter);
    }

    public void stopMonitoring() {
        try {
            if (systemReceiver != null) {
                context.unregisterReceiver(systemReceiver);
                systemReceiver = null;
            }
        } catch (Exception ignored) {}
    }
}
