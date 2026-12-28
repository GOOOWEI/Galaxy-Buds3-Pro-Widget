package com.goowei.budsclassicwidget;

import android.app.Application;
import android.appwidget.AppWidgetManager;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.os.Handler;
import android.os.Looper;
import android.widget.RemoteViews;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class XposedEntry implements IXposedHookLoadPackage {
    private static final String TAG = "[BudsClassicWidget] ";

    // Official Samsung internal widget actions (same in 6.1 and 8.5)
    private static final String WIDGET_OPT_OFF = "com.samsung.accessory.appwidget.WIDGET_ACTION_UPDATE_QUICK_CONTROL_OPTION_1";
    private static final String WIDGET_OPT_AMBIENT = "com.samsung.accessory.appwidget.WIDGET_ACTION_UPDATE_QUICK_CONTROL_OPTION_2";
    private static final String WIDGET_OPT_ADAPTIVE = "com.samsung.accessory.appwidget.WIDGET_ACTION_UPDATE_QUICK_CONTROL_OPTION_3";
    private static final String WIDGET_OPT_ANC = "com.samsung.accessory.appwidget.WIDGET_ACTION_UPDATE_QUICK_CONTROL_OPTION_4";
    private static final String CORE = "com.samsung.accessory.hearablemgr.core.service.CoreService.ACTION_";
    private static final String NOISE = CORE + "MSG_ID_NOISE_CONTROLS_UPDATE";
    private static final String EXTENDED = CORE + "MSG_ID_EXTENDED_STATUS_UPDATED";
    private static final String SUPPORTED = "8.5.26112751";
    private final ModeQueue modes = new ModeQueue();
    private boolean disconnecting;
    private boolean connecting;
    private long waitForBatteryUntil;
    private long lastSent;
    private int retries;
    private final Runnable serviceRetry = () -> pushState(sApp, "retry");
    private final Runnable update = () -> pushState(sApp, "update");
    private final Runnable dispatch = this::dispatchMode;

    private static volatile boolean sInitialized = false;
    private static volatile Application sApp = null;
    private static volatile ClassLoader sLoader = null;
    private static volatile String sParanVersion = "unknown";
    private static volatile String sLastPayload = "";
    private static volatile Handler sMainHandler = null;

    private static Handler mainHandler() {
        Handler h = sMainHandler;
        if (h == null) {
            Looper looper = Looper.getMainLooper();
            if (looper == null) return null;
            h = new Handler(looper);
            sMainHandler = h;
        }
        return h;
    }

    private static void postMainDelayed(Runnable r, long delayMs) {
        Handler h = mainHandler();
        if (h != null) {
            h.postDelayed(r, delayMs);
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!Prefs.PKG_PARAN.equals(lpparam.packageName) || !Prefs.PKG_PARAN.equals(lpparam.processName)) {
            return;
        }
        sLoader = lpparam.classLoader;
        XposedBridge.log(TAG + "Loaded in " + lpparam.processName);

        hookApplicationOnCreate(lpparam.classLoader);
        hookUpdateAppWidget();
    }

    private void hookApplicationOnCreate(ClassLoader cl) {
        try {
            XposedHelpers.findAndHookMethod(
                    "com.samsung.accessory.hearablemgr.Application",
                    cl,
                    "onCreate",
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Application app = (Application) param.thisObject;
                            if (app != null && !sInitialized) {
                                sInitialized = true;
                                sApp = app;
                                sParanVersion = readVersionName(app);
                                try {
                                    registerReceivers(app);
                                } catch (Throwable error) {
                                    Log.e("BudsBridge", "Registration failed", error);
                                    return;
                                }
                                Log.i("BudsBridge", "Bridge ready, Samsung " + sParanVersion);
                                XposedBridge.log(TAG + "Initialized bridge for paranmgr " + sParanVersion);
                                // Delay initial sync slightly so CoreService finishes binding
                                postMainDelayed(() -> pushState(app, "init"), 1500);
                            }
                        }
                    }
            );
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Failed to hook Application.onCreate: " + t);
        }
    }

    private void hookUpdateAppWidget() {
        try {
            XposedHelpers.findAndHookMethod(
                    AppWidgetManager.class,
                    "updateAppWidget",
                    int.class,
                    RemoteViews.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (sApp != null) {
                                Handler handler = mainHandler();
                                handler.removeCallbacks(update);
                                handler.postDelayed(update, 120);
                            }
                        }
                    }
            );
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Failed to hook AppWidgetManager.updateAppWidget: " + t);
        }
    }

    private void registerReceivers(Application app) {
        // 1. External command receiver from our classic widget APK
        BroadcastReceiver cmdReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null || intent.getAction() == null) return;
                String action = intent.getAction();
                if (Prefs.ACTION_PARAN_SYNC.equals(action)) {
                    pushState(app, "sync_req");
                } else if (Prefs.ACTION_PARAN_CMD.equals(action)) {
                    int mode = intent.getIntExtra(Prefs.EXTRA_MODE, -1);
                    if (!ModeQueue.valid(mode)) return;
                    if (!pushState(app, "preflight")) return;
                    modes.request(mode, SystemClock.elapsedRealtime());
                    dispatchMode();
                }
            }
        };
        IntentFilter commands = new IntentFilter(Prefs.ACTION_PARAN_CMD);
        commands.addAction(Prefs.ACTION_PARAN_SYNC);
        register(app, cmdReceiver, commands, Prefs.PKG_SELF + ".COMMAND", true);

        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if ((CORE + "DEVICE_DISCONNECTED").equals(action)
                        || (CORE + "DEVICE_DISCONNECTING").equals(action)) {
                    disconnecting = true;
                    connecting = false;
                    pushState(app, "disconnect");
                } else if ((CORE + "DEVICE_CONNECTING").equals(action)) {
                    disconnecting = false;
                    connecting = true;
                    pushState(app, "connecting");
                } else if ((CORE + "DEVICE_CONNECTED").equals(action)) {
                    disconnecting = connecting = false;
                    waitForBatteryUntil = SystemClock.elapsedRealtime() + 3000;
                    retries = 0;
                    pushState(app, "connect");
                    postMainDelayed(update, 500);
                } else if (NOISE.equals(action) || EXTENDED.equals(action)) {
                    // These events follow parsing of an earbud message in Samsung 8.5.
                    if (EXTENDED.equals(action)) {
                        connecting = false;
                        waitForBatteryUntil = 0;
                    }
                    pushState(app, "device");
                } else {
                    if ((CORE + "MSG_ID_STATUS_UPDATED").equals(action)) waitForBatteryUntil = 0;
                    mainHandler().removeCallbacks(update);
                    postMainDelayed(update, 120);
                }
            }
        };
        IntentFilter events = new IntentFilter(NOISE);
        events.addAction(EXTENDED);
        for (String event : new String[]{"DEVICE_CONNECTED", "DEVICE_CONNECTING",
                "DEVICE_DISCONNECTED", "DEVICE_DISCONNECTING", "MSG_ID_STATUS_UPDATED"}) {
            events.addAction(CORE + event);
        }
        events.addAction("com.samsung.accessory.paranmgr.ACTION_BATTERY_INFORMATION");
        register(app, receiver, events, Prefs.PKG_PARAN + ".permission.SIGNATURE", false);
    }

    private void register(Context app, BroadcastReceiver receiver, IntentFilter filter,
                          String permission, boolean exported) {
        if (Build.VERSION.SDK_INT >= 33) {
            app.registerReceiver(receiver, filter, permission, null,
                    exported ? Context.RECEIVER_EXPORTED : Context.RECEIVER_NOT_EXPORTED);
        } else {
            app.registerReceiver(receiver, filter, permission, null);
        }
    }

    private void dispatchMode() {
        mainHandler().removeCallbacks(dispatch);
        if (!modes.pending()) return;
        long now = SystemClock.elapsedRealtime();
        if (modes.expired(now)) {
            modes.clearRequest();
            pushState(sApp, "timeout");
            return;
        }
        if (modes.delay(now) == 0) {
            if (!pushState(sApp, "preflight")) return;
            int mode = modes.take(now);
            if (mode < 0) return;
            try {
                String[] actions = {WIDGET_OPT_OFF, WIDGET_OPT_ANC, WIDGET_OPT_AMBIENT, WIDGET_OPT_ADAPTIVE};
                Class<?> provider = XposedHelpers.findClass(
                        "com.samsung.accessory.hearablemgr.core.appwidget.WidgetBudsControllerProvider", sLoader);
                Intent command = new Intent(actions[mode]).setComponent(
                        new ComponentName(Prefs.PKG_PARAN, provider.getName()));
                provider.getMethod("onReceive", Context.class, Intent.class)
                        .invoke(provider.getDeclaredConstructor().newInstance(), sApp, command);
                Log.i("BudsBridge", "Requested mode " + mode);
            } catch (Throwable e) {
                Log.e("BudsBridge", "Command failed", e);
                modes.clearRequest();
                pushState(sApp, "failed");
                return;
            }
        }
        pushState(sApp, "pending");
        if (modes.pending()) postMainDelayed(dispatch, modes.delay(SystemClock.elapsedRealtime()));
    }

    private boolean pushState(Application app, String source) {
        try {
            if (!SUPPORTED.equals(sParanVersion)) return unavailable(app, "unsupported");
            // The service can disappear before the final DISCONNECTED broadcast arrives.
            if (disconnecting) {
                if (!"update".equals(source) || !sLastPayload.endsWith("|offline")) {
                    return unavailable(app, "offline");
                }
                return false;
            }
            Class<?> appCls = XposedHelpers.findClass("com.samsung.accessory.hearablemgr.Application", sLoader);
            Field serviceField = appCls.getDeclaredField("x");
            serviceField.setAccessible(true);
            Object coreService = serviceField.get(null);
            if (coreService == null) {
                mainHandler().removeCallbacks(serviceRetry);
                if (retries < 3) postMainDelayed(serviceRetry, 1000L << retries++);
                return unavailable(app, "no_svc");
            }
            retries = 0;
            mainHandler().removeCallbacks(serviceRetry);
            // 8.5 chooses the connection flag or the BluetoothDevice according to
            // its transport. Requiring both rejects valid classic SPP sessions.
            boolean connected = !connecting
                    && Boolean.TRUE.equals(XposedHelpers.callMethod(coreService, "y"));
            if (!connected) {
                if ("update".equals(source) && sLastPayload.endsWith("|offline")) return false;
                return unavailable(app, connecting ? "connecting" : "offline");
            }

            // Device name: CoreService.h (BluetoothDevice)
            String deviceName = "Galaxy Buds3 Pro";
            try {
                Object btDev = XposedHelpers.getObjectField(coreService, "h");
                if (btDev instanceof BluetoothDevice) {
                    BluetoothDevice dev = (BluetoothDevice) btDev;
                    String alias = null;
                    if (Build.VERSION.SDK_INT >= 30) {
                        try { alias = dev.getAlias(); } catch (SecurityException ignored) {}
                    }
                    if (alias == null || alias.trim().isEmpty()) {
                        try { alias = dev.getName(); } catch (SecurityException ignored) {}
                    }
                    if (alias != null && !alias.trim().isEmpty()) {
                        deviceName = alias.trim();
                    }
                }
            } catch (Throwable ignored) {}

            // Fallback device name via LA7/j;->d(Context) if available
            if ("Galaxy Buds3 Pro".equals(deviceName)) {
                try {
                    Class<?> utilCls = XposedHelpers.findClassIfExists("A7.j", sLoader);
                    if (utilCls != null) {
                        Method d = utilCls.getDeclaredMethod("d", Context.class);
                        d.setAccessible(true);
                        Object res = d.invoke(null, app);
                        if (res instanceof String && !((String) res).trim().isEmpty()) {
                            deviceName = ((String) res).trim();
                        }
                    }
                } catch (Throwable ignored) {}
            }

            // EarBudsInfo: CoreService.e (Lt7/a;)
            Object info = getObjectFieldSafe(coreService, "e");
            if (info == null) return unavailable(app, "no_svc");
            int batL = battery(info, "g"), batR = battery(info, "h");
            int batI = battery(info, "i"), batCase = battery(info, "j");
            if (SystemClock.elapsedRealtime() < waitForBatteryUntil) {
                batL = batR = batI = batCase = -1;
            } else if (batL == 0 && batR == 0 && batCase == 0) {
                // Before the first status packet Samsung populates all fields with zero.
                batL = batR = batI = batCase = -1;
            }
            boolean chgL = XposedHelpers.getBooleanField(info, "L");
            boolean chgR = XposedHelpers.getBooleanField(info, "M");
            boolean chgCase = XposedHelpers.getBooleanField(info, "N");
            int reported = readInt(info, "w0");
            if (!ModeQueue.valid(reported)) return unavailable(app, "invalid");
            if (SystemClock.elapsedRealtime() >= waitForBatteryUntil || "device".equals(source)) {
                modes.observe(reported, "device".equals(source));
            }
            if (!modes.pending()) mainHandler().removeCallbacks(dispatch);
            if (!"preflight".equals(source)) {
                sendState(app, true, deviceName, batL, batR, batI, batCase, chgL, chgR, chgCase, modes.mode(), source);
            }
            return true;
        } catch (Throwable t) {
            Log.e("BudsBridge", "Cannot read Samsung state", t);
            return unavailable(app, "invalid");
        }
    }

    private boolean unavailable(Application app, String source) {
        modes.disconnect();
        mainHandler().removeCallbacks(dispatch);
        sendState(app, false, "Galaxy Buds3 Pro", -1, -1, -1, -1, false, false, false, -1, source);
        return false;
    }

    private void sendState(
            Context ctx,
            boolean connected,
            String deviceName,
            int batL, int batR, int batI, int batCase,
            boolean chgL, boolean chgR, boolean chgCase,
            int noise,
            String source
    ) {
        // Deduplicate passive updates to avoid redundant cross-process IPC and save power
        String payload = connected + "|" + deviceName + "|"
                + batL + "|" + batR + "|" + batI + "|" + batCase + "|"
                + chgL + "|" + chgR + "|" + chgCase + "|" + noise;
        payload += "|" + modes.pending() + "|" + (connected ? "online" : source);
        long now = SystemClock.elapsedRealtime();
        if (payload.equals(sLastPayload) && ("update".equals(source)
                || ("device".equals(source) && now - lastSent < 5000))) return;
        Intent i = new Intent(Prefs.ACTION_STATE_UPDATE);
        i.putExtra(Prefs.KEY_PENDING, modes.pending());
        i.putExtra(Prefs.KEY_ELAPSED, SystemClock.elapsedRealtime());
        i.setComponent(new ComponentName(Prefs.PKG_SELF, Prefs.PKG_SELF + ".StateReceiver"));
        i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        i.putExtra(Prefs.EXTRA_CONNECTED, connected);
        i.putExtra(Prefs.EXTRA_DEVICE_NAME, deviceName);
        i.putExtra(Prefs.EXTRA_BAT_L, batL);
        i.putExtra(Prefs.EXTRA_BAT_R, batR);
        i.putExtra(Prefs.EXTRA_BAT_I, batI);
        i.putExtra(Prefs.EXTRA_BAT_CASE, batCase);
        i.putExtra(Prefs.EXTRA_CHG_L, chgL);
        i.putExtra(Prefs.EXTRA_CHG_R, chgR);
        i.putExtra(Prefs.EXTRA_CHG_CASE, chgCase);
        i.putExtra(Prefs.EXTRA_NOISE, noise);
        i.putExtra(Prefs.EXTRA_VERSION, sParanVersion);
        i.putExtra(Prefs.EXTRA_SOURCE, source);
        try {
            ctx.sendBroadcast(i);
            sLastPayload = payload;
            lastSent = now;
            Log.i("BudsBridge", source + " connected=" + connected + " mode=" + noise
                    + " pending=" + modes.pending());
        } catch (RuntimeException e) {
            Log.e("BudsBridge", "Delivery failed", e);
        }
    }

    private static Object getObjectFieldSafe(Object obj, String name) {
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(obj);
        } catch (Throwable t) {
            return null;
        }
    }

    private static int readInt(Object obj, String name) throws ReflectiveOperationException {
        Field field = obj.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(obj);
    }

    private static int battery(Object obj, String name) throws ReflectiveOperationException {
        int value = readInt(obj, name);
        return value >= 0 && value <= 100 ? value : -1;
    }

    private static String readVersionName(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionName != null ? pi.versionName : "unknown";
        } catch (Throwable t) {
            return "unknown";
        }
    }

}
