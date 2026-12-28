package com.goowei.budsclassicwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/** One non-waking check shared by all widgets. Android may defer it during sleep. */
public final class RefreshReceiver extends BroadcastReceiver {
    static void schedule(Context ctx, long delay) {
        if (!BudsClassicWidgetProvider.hasWidgets(ctx)) return;
        PendingIntent check = PendingIntent.getBroadcast(ctx, 901, new Intent(ctx, RefreshReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        ctx.getSystemService(AlarmManager.class).set(AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + delay, check);
    }

    @Override public void onReceive(Context ctx, Intent intent) {
        if (!BudsClassicWidgetProvider.hasWidgets(ctx)) return;
        BudsClassicWidgetProvider.updateAll(ctx);
        Prefs.requestSync(ctx);
    }
}
