package com.goowei.budsclassicwidget;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;

public final class Prefs {
    public static final String PKG_SELF = "com.goowei.budsclassicwidget";
    public static final String PKG_PARAN = "com.samsung.accessory.paranmgr";
    public static final String PKG_WEARABLE = "com.samsung.android.app.watchmanager";

    // Cross-process IPC actions
    public static final String ACTION_STATE_UPDATE = "com.goowei.budsclassicwidget.ACTION_STATE_UPDATE";
    public static final String ACTION_PARAN_CMD = "com.goowei.budsclassicwidget.ACTION_PARAN_CMD";
    public static final String ACTION_PARAN_SYNC = "com.goowei.budsclassicwidget.ACTION_PARAN_SYNC";

    // Widget internal actions
    public static final String ACTION_SET_MODE = "com.goowei.budsclassicwidget.ACTION_SET_MODE";
    public static final String ACTION_OPEN_APP = "com.goowei.budsclassicwidget.ACTION_OPEN_APP";
    public static final String ACTION_REFRESH = "com.goowei.budsclassicwidget.ACTION_REFRESH";

    // Extras
    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_CONNECTED = "connected";
    public static final String EXTRA_DEVICE_NAME = "device_name";
    public static final String EXTRA_BAT_L = "bat_l";
    public static final String EXTRA_BAT_R = "bat_r";
    public static final String EXTRA_BAT_I = "bat_i";
    public static final String EXTRA_BAT_CASE = "bat_case";
    public static final String EXTRA_CHG_L = "chg_l";
    public static final String EXTRA_CHG_R = "chg_r";
    public static final String EXTRA_CHG_CASE = "chg_case";
    public static final String EXTRA_NOISE = "noise";
    public static final String EXTRA_VERSION = "paran_ver";
    public static final String EXTRA_SOURCE = "source";

    // Preference file & keys
    private static final String PREF_NAME = "buds_classic_prefs";
    public static final String KEY_HAS_STATE = "has_state";
    public static final String KEY_CONNECTED = "connected";
    public static final String KEY_DEVICE_NAME = "device_name";
    public static final String KEY_BAT_L = "bat_l";
    public static final String KEY_BAT_R = "bat_r";
    public static final String KEY_BAT_I = "bat_i";
    public static final String KEY_BAT_CASE = "bat_case";
    public static final String KEY_CHG_L = "chg_l";
    public static final String KEY_CHG_R = "chg_r";
    public static final String KEY_CHG_CASE = "chg_case";
    public static final String KEY_NOISE = "noise";
    public static final String KEY_LAST_TS = "last_ts";
    public static final String KEY_PARAN_VER = "paran_ver";
    public static final String KEY_LAST_SOURCE = "last_source";

    // Appearance settings
    public static final String KEY_THEME = "theme"; // 0=system, 1=light, 2=dark
    public static final String KEY_OPACITY = "opacity"; // 0..100
    public static final String KEY_SHOW_ALL_ICONS = "show_all_icons"; // false=classic dots, true=4 icons
    public static final String KEY_SPLIT_BATTERY = "split_battery"; // false=smart merge <=15%, true=always split
    public static final String KEY_STRIP_SUFFIX = "strip_suffix"; // hide device suffix
    public static final String KEY_MATERIAL = "material"; // 0=classic, 1=frosted, 2=liquid, 3=clear
    public static final String KEY_RADIUS = "radius_dp"; // 0..36 dp
    public static final String KEY_SMOOTHNESS = "smoothness"; // 0=circle, 50=Xiaomi n=3, 100=Apple n=4
    public static final String KEY_NATIVE_BLUR_PREVIEW = "native_blur_preview"; // test real MiBackgroundBlur in MainActivity
    public static final String KEY_NATIVE_BLUR_RADIUS = "native_blur_radius"; // 0..200 px
    public static final String KEY_SHOW_ADAPTIVE = "show_adaptive"; // false=3 slots (Off/Ambient/ANC), true=4 slots

    static final String KEY_ELAPSED = "elapsed";
    static final String KEY_PENDING = "pending";
    private static final String KEY_BOOT = "boot";
    private static final String TAG = "BudsWidget";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Runnable retry, timeout;
    private static long commandStart = -1;

    private Prefs() {}

    private static int boot(Context ctx) {
        return Settings.Global.getInt(ctx.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
    }

    static LinkState link(Context ctx) {
        SharedPreferences p = sp(ctx);
        int savedBoot = p.getInt(KEY_BOOT, -1);
        int currentBoot = boot(ctx);
        boolean fresh = ModeQueue.fresh(savedBoot, currentBoot,
                p.getLong(KEY_ELAPSED, -1), SystemClock.elapsedRealtime());
        return LinkState.resolve(p.getBoolean(KEY_HAS_STATE, false), p.getBoolean(KEY_CONNECTED, false),
                p.getString(KEY_LAST_SOURCE, ""), fresh, currentBoot >= 0 && savedBoot == currentBoot);
    }

    static String status(Context ctx) { return link(ctx).label; }

    static String feedback(String source) {
        if ("timeout".equals(source)) return "耳机未确认切换，请检查佩戴状态";
        if ("failed".equals(source)) return "模式切换失败";
        return null;
    }

    public static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static void saveState(Context ctx, Intent intent) {
        long now = SystemClock.elapsedRealtime();
        long stamp = intent.getLongExtra(KEY_ELAPSED, -1);
        int boot = boot(ctx);
        SharedPreferences p = sp(ctx);
        if (stamp < 0 || stamp > now || now - stamp > 15000
                || (boot == p.getInt(KEY_BOOT, -1) && stamp < p.getLong(KEY_ELAPSED, -1))) return;
        boolean pending = intent.getBooleanExtra(KEY_PENDING, false);
        String source = intent.getStringExtra(EXTRA_SOURCE);
        if (source == null) return;
        boolean command = commandStart >= 0;
        if (!command || (stamp >= commandStart && !pending &&
                (!intent.getBooleanExtra(EXTRA_CONNECTED, false) || "device".equals(source)
                        || feedback(source) != null))) {
            cancelTimeout();
        }
        boolean previouslyOffline = link(ctx) == LinkState.OFFLINE;
        if (previouslyOffline && "no_svc".equals(source)) source = "offline";
        p.edit()
                .putBoolean(KEY_HAS_STATE, true)
                .putInt(KEY_BOOT, boot)
                .putLong(KEY_ELAPSED, stamp)
                .putBoolean(KEY_PENDING, pending)
                .putBoolean(KEY_CONNECTED, intent.getBooleanExtra(EXTRA_CONNECTED, false))
                .putString(KEY_DEVICE_NAME, safeName(intent.getStringExtra(EXTRA_DEVICE_NAME)))
                .putInt(KEY_BAT_L, intent.getIntExtra(EXTRA_BAT_L, -1))
                .putInt(KEY_BAT_R, intent.getIntExtra(EXTRA_BAT_R, -1))
                .putInt(KEY_BAT_I, intent.getIntExtra(EXTRA_BAT_I, -1))
                .putInt(KEY_BAT_CASE, intent.getIntExtra(EXTRA_BAT_CASE, -1))
                .putBoolean(KEY_CHG_L, intent.getBooleanExtra(EXTRA_CHG_L, false))
                .putBoolean(KEY_CHG_R, intent.getBooleanExtra(EXTRA_CHG_R, false))
                .putBoolean(KEY_CHG_CASE, intent.getBooleanExtra(EXTRA_CHG_CASE, false))
                .putInt(KEY_NOISE, intent.getIntExtra(EXTRA_NOISE, 0))
                .putString(KEY_PARAN_VER, intent.getStringExtra(EXTRA_VERSION))
                .putString(KEY_LAST_SOURCE, source)
                .putInt("misses", 0)
                .putLong(KEY_LAST_TS, System.currentTimeMillis())
                .apply();
        String message = feedback(source);
        if (command && !pending && !intent.getBooleanExtra(EXTRA_CONNECTED, false)) message = status(ctx);
        if (message != null) Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show();

        RefreshReceiver.schedule(ctx, pending ? ModeQueue.WATCHDOG_MS + 1000 : ModeQueue.REFRESH_MS);
        try {
            BatteryMonitor.record(ctx, source);
        } catch (RuntimeException e) {
            Log.w(TAG, "Battery history unavailable", e);
        }
    }

    public static boolean isDarkTheme(Context ctx) {
        int theme = sp(ctx).getInt(KEY_THEME, 0);
        if (theme == 1) return false;
        if (theme == 2) return true;
        int mask = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mask == Configuration.UI_MODE_NIGHT_YES;
    }

    public static String safeName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "Galaxy Buds3 Pro";
        }
        return name.trim();
    }

    public static String displayName(Context ctx, String raw, boolean compact) {
        String name = safeName(raw);
        boolean strip = compact || sp(ctx).getBoolean(KEY_STRIP_SUFFIX, false);
        if (strip) {
            name = name.replaceAll("\\s*\\([0-9A-Fa-f]{4}\\)$", "").trim();
        }
        if (compact && name.startsWith("Galaxy ")) {
            name = name.substring("Galaxy ".length()).trim();
        }
        return name.isEmpty() ? "Buds3 Pro" : name;
    }

    public static String modeLabel(int mode) {
        switch (mode) {
            case 1: return "主动降噪 (ANC)";
            case 2: return "环境音";
            case 3: return "自适应";
            case 0: return "关闭";
            default: return "未知";
        }
    }

    private static void cancelTimeout() {
        if (timeout != null) MAIN.removeCallbacks(timeout);
        if (retry != null) MAIN.removeCallbacks(retry);
        timeout = retry = null;
        commandStart = -1;
    }

    private static void send(Context ctx, String action, int mode) {
        try {
            Intent i = new Intent(action).setPackage(PKG_PARAN);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            if (ModeQueue.valid(mode)) i.putExtra(EXTRA_MODE, mode);
            ctx.sendBroadcast(i);
        } catch (RuntimeException e) {
            Log.e(TAG, "Could not contact plugin", e);
        }
    }

    static void requestSync(Context context) {
        if (timeout != null) return;
        Context ctx = context.getApplicationContext();
        send(ctx, ACTION_PARAN_SYNC, -1);
        retry = () -> send(ctx, ACTION_PARAN_SYNC, -1);
        MAIN.postDelayed(retry, 1300);
        watch(ctx, 3600);
    }

    private static void watch(Context ctx, long delay) {
        timeout = () -> {
            boolean command = commandStart >= 0;
            cancelTimeout();
            Log.w(TAG, "Bridge response timeout");
            SharedPreferences p = sp(ctx);
            boolean offline = link(ctx) == LinkState.OFFLINE;
            int misses = Math.min(3, p.getInt("misses", 0) + 1);
            p.edit().putBoolean(KEY_HAS_STATE, true).putBoolean(KEY_CONNECTED, false)
                    .putInt("misses", misses).putInt(KEY_NOISE, -1)
                    .putBoolean(KEY_PENDING, false).putString(KEY_LAST_SOURCE, offline ? "offline" : "unreachable")
                    .putInt(KEY_BOOT, boot(ctx)).putLong(KEY_ELAPSED, SystemClock.elapsedRealtime())
                    .apply();
            BudsClassicWidgetProvider.updateAll(ctx);
            if (!offline && misses < 3) RefreshReceiver.schedule(ctx, misses == 1 ? 90_000 : 600_000);
            if (command) Toast.makeText(ctx, "插件未响应，请打开智能穿戴后重试", Toast.LENGTH_SHORT).show();
        };
        MAIN.postDelayed(timeout, delay);
    }

    static void sendModeCommand(Context context, int mode) {
        if (!ModeQueue.valid(mode)) return;
        Context ctx = context.getApplicationContext();
        cancelTimeout();
        commandStart = SystemClock.elapsedRealtime();
        send(ctx, ACTION_PARAN_CMD, mode);
        watch(ctx, ModeQueue.WATCHDOG_MS);
    }

    static Intent wearable(Context ctx) {
        return ctx.getPackageManager().getLaunchIntentForPackage(PKG_WEARABLE);
    }

    static void sendOpenCommand(Context ctx) {
        try {
            Intent launch = wearable(ctx);
            if (launch != null) {
                ctx.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "Launch failed", e);
        }
        Toast.makeText(ctx, "无法打开智能穿戴，请检查安装状态", Toast.LENGTH_SHORT).show();
    }
}
