package com.goowei.budsclassicwidget;

import android.app.Activity;
import android.app.PendingIntent;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

public final class NoiseTile extends TileService {
    static final String AMBIENT = "tile_ambient";
    private static final String LABEL = "Buds 降噪";
    private final SharedPreferences.OnSharedPreferenceChangeListener listener = (prefs, key) -> {
        if (Prefs.KEY_ELAPSED.equals(key) || Prefs.KEY_PENDING.equals(key) || AMBIENT.equals(key)) render();
    };

    @Override public void onStartListening() {
        super.onStartListening();
        Prefs.sp(this).registerOnSharedPreferenceChangeListener(listener);
        render();
        Prefs.requestSync(this);
    }

    @Override public void onStopListening() {
        Prefs.sp(this).unregisterOnSharedPreferenceChangeListener(listener);
        super.onStopListening();
    }

    private void render() {
        Tile tile = getQsTile();
        if (tile == null) return;
        SharedPreferences prefs = Prefs.sp(this);
        LinkState link = Prefs.link(this);
        boolean live = link == LinkState.LIVE;
        int mode = prefs.getInt(Prefs.KEY_NOISE, -1);
        String text = live ? Prefs.modeLabel(mode) : link.label;
        if (live && prefs.getBoolean(Prefs.KEY_PENDING, false)) text = "正在切换…";
        tile.setLabel(LABEL);
        tile.setSubtitle(text);
        tile.setContentDescription(LABEL + "，" + text);
        tile.setState(live && mode == 1 ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        if (isLocked()) unlockAndRun(this::toggle);
        else toggle();
    }

    private void toggle() {
        SharedPreferences prefs = Prefs.sp(this);
        if (Prefs.link(this) != LinkState.LIVE) {
            Intent open = Prefs.wearable(this);
            if (open == null) open = new Intent(this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 213, open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            } else startActivityAndCollapse(open);
            return;
        }
        int current = prefs.getInt(Prefs.KEY_NOISE, -1);
        if (!ModeQueue.valid(current) || prefs.getBoolean(Prefs.KEY_PENDING, false)) {
            Prefs.requestSync(this);
            return;
        }
        Prefs.sendModeCommand(this, ModeQueue.tileTarget(current, prefs.getBoolean(AMBIENT, false)));
    }

    static void add(Activity activity) {
        Runnable manual = () -> Toast.makeText(activity, "在控制中心编辑快捷开关，添加「Buds 降噪」",
                Toast.LENGTH_LONG).show();
        if (Build.VERSION.SDK_INT < 33) {
            manual.run();
            return;
        }
        try {
            activity.getSystemService(StatusBarManager.class).requestAddTileService(
                    new ComponentName(activity, NoiseTile.class), LABEL,
                    Icon.createWithResource(activity, R.drawable.ic_buds_tile),
                    activity.getMainExecutor(), result -> {
                        if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                                || result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                            Toast.makeText(activity, "控制中心已添加 Buds 降噪", Toast.LENGTH_SHORT).show();
                        } else if (result != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED) {
                            manual.run();
                        }
                    });
        } catch (RuntimeException unsupported) { manual.run(); }
    }
}
