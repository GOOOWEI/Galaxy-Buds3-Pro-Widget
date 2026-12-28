package com.goowei.budsclassicwidget.test;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import com.goowei.budsclassicwidget.BudsClassicWidgetProvider;
import com.goowei.budsclassicwidget.Prefs;
import com.goowei.budsclassicwidget.R;

public final class ModeTest extends Instrumentation {
    private Context ctx;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }

    private void click(boolean compact, int id) {
        runOnMainSync(() -> {
            View root = BudsClassicWidgetProvider.buildRemoteViews(ctx, compact)
                    .apply(ctx, new FrameLayout(ctx));
            if (!root.findViewById(id).performClick()) throw new AssertionError("Button has no action");
        });
    }

    private boolean awaitMode(int mode, long since) {
        for (int i = 0; i < 60; i++) {
            SystemClock.sleep(100);
            if (prefs.getLong(Prefs.KEY_LAST_TS, 0) >= since
                    && prefs.getBoolean(Prefs.KEY_CONNECTED, false)
                    && !prefs.getBoolean("pending", false)
                    && prefs.getInt(Prefs.KEY_NOISE, -1) == mode
                    && "device".equals(prefs.getString(Prefs.KEY_LAST_SOURCE, ""))) return true;
        }
        return false;
    }

    @Override public void onStart() {
        ctx = getTargetContext();
        prefs = Prefs.sp(ctx);
        Bundle results = new Bundle();
        boolean applied = false, restored = false;
        try {
            long start = System.currentTimeMillis();
            runOnMainSync(() -> BudsClassicWidgetProvider.updateAll(ctx));
            ctx.sendBroadcast(new android.content.Intent(Prefs.ACTION_PARAN_SYNC).setPackage(Prefs.PKG_PARAN));
            for (int i=0; i<40 && prefs.getLong(Prefs.KEY_LAST_TS, 0)<start; i++) SystemClock.sleep(100);
            if (prefs.getLong(Prefs.KEY_LAST_TS, 0)<start || !prefs.getBoolean(Prefs.KEY_CONNECTED, false)
                    || prefs.getInt(Prefs.KEY_NOISE, -1) != 0 || prefs.getBoolean("pending", false))
                throw new AssertionError("Expected connected and OFF, aborting before switching");
            try {
                start = System.currentTimeMillis();
                click(false, R.id.btn_anc);
                applied = awaitMode(1, start);
            } finally {
                SystemClock.sleep(1750);
                start = System.currentTimeMillis();
                click(true, R.id.btn_off);
                restored = awaitMode(0, start);
            }
        } catch (Throwable t) { results.putString("error", t.toString()); }
        results.putBoolean("ancConfirmed", applied);
        results.putBoolean("offConfirmed", restored);
        finish(applied && restored ? -1 : 0, results);
    }
}
