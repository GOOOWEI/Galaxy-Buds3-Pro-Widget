package com.goowei.budsclassicwidget;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.format.DateUtils;
import android.util.Log;

final class BatteryMonitor {
    static final String ENABLED = "battery_alerts";
    private static final String WARNED = "battery_warned";
    private static final String SUMMARY = "battery_summary";
    private static final String WHEN = "battery_when";
    private static final String NAME = "battery_device";
    private static final String CHANNEL = "buds_low";
    private static final int ID = 760;

    static boolean allowed(Context ctx) {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager manager = ctx.getSystemService(NotificationManager.class);
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
        return manager.areNotificationsEnabled() && (channel == null ||
                channel.getImportance() != NotificationManager.IMPORTANCE_NONE);
    }

    static void enable(Context ctx, boolean enabled) {
        Prefs.sp(ctx).edit().putBoolean(ENABLED, enabled).remove(WARNED).apply();
        if (!enabled) ctx.getSystemService(NotificationManager.class).cancel(ID);
        else Prefs.requestSync(ctx);
    }

    static String history(Context ctx) {
        SharedPreferences p = Prefs.sp(ctx);
        long ts = p.getLong(WHEN, 0);
        if (ts <= 0) return "";
        String time = DateUtils.formatDateTime(ctx, ts, DateUtils.FORMAT_SHOW_TIME
                | DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_NUMERIC_DATE);
        return "\n上次电量（" + time + "）  " + p.getString(SUMMARY, "");
    }

    static void record(Context ctx, String source) {
        SharedPreferences p = Prefs.sp(ctx);
        if (!p.getBoolean(Prefs.KEY_CONNECTED, false)) return;
        int[] levels = {p.getInt(Prefs.KEY_BAT_L,-1), p.getInt(Prefs.KEY_BAT_R,-1),
                p.getInt(Prefs.KEY_BAT_CASE,-1)};
        boolean[] charging = {p.getBoolean(Prefs.KEY_CHG_L,false), p.getBoolean(Prefs.KEY_CHG_R,false),
                p.getBoolean(Prefs.KEY_CHG_CASE,false)};
        String summary = BatteryPolicy.summary(levels, 7);
        if (summary.isEmpty()) return;
        String name = p.getString(Prefs.KEY_DEVICE_NAME, "");
        boolean changed = !name.equals(p.getString(NAME, ""));
        int previous = changed ? 0 : p.getInt(WARNED, 0);
        SharedPreferences.Editor editor = p.edit();
        if (changed || !summary.equals(p.getString(SUMMARY, "")) || "device".equals(source)) {
            editor.putString(SUMMARY, summary).putString(NAME, name)
                    .putLong(WHEN, System.currentTimeMillis());
        }
        if (changed) editor.remove(WARNED);
        editor.apply();
        if (!p.getBoolean(ENABLED, false) || !allowed(ctx)) return;
        int next = BatteryPolicy.alerts(previous, levels, charging);
        int low = next & ~previous;
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (low != 0) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,
                    "耳机与充电盒低电量", NotificationManager.IMPORTANCE_LOW));
            PendingIntent open = PendingIntent.getActivity(ctx, ID, new Intent(ctx, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification notification = new Notification.Builder(ctx, CHANNEL)
                    .setSmallIcon(R.drawable.ic_buds_tile).setContentTitle("Buds 电量偏低")
                    .setContentText(BatteryPolicy.summary(levels, low))
                    .setContentIntent(open).setAutoCancel(true).setOnlyAlertOnce(true).build();
            try {
                nm.notify(ID, notification);
            } catch (SecurityException denied) {
                Log.w("BudsWidget", "Notifications not allowed", denied);
                return;
            }
        } else if (next == 0 && (changed || previous != 0)) nm.cancel(ID);
        if (next != previous) p.edit().putInt(WARNED, next).apply();
    }
}
