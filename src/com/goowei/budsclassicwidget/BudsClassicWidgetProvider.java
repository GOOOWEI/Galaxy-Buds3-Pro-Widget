package com.goowei.budsclassicwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.RemoteViews;

public class BudsClassicWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        appWidgetManager.updateAppWidget(appWidgetIds, buildRemoteViews(context,
                this instanceof BudsClassic2x1WidgetProvider));
        Prefs.requestSync(context);
    }

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        Prefs.requestSync(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (Prefs.ACTION_SET_MODE.equals(action)) {
            int mode = intent.getIntExtra(Prefs.EXTRA_MODE, -1);
            Prefs.sendModeCommand(context, mode);
        } else if (Prefs.ACTION_OPEN_APP.equals(action)) {
            Prefs.sendOpenCommand(context);
        } else if (Prefs.ACTION_REFRESH.equals(action)) {
            updateAll(context);
            Prefs.requestSync(context);
        }
    }

    static boolean hasWidgets(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        return mgr.getAppWidgetIds(new ComponentName(ctx, BudsClassicWidgetProvider.class)).length > 0
                || mgr.getAppWidgetIds(new ComponentName(ctx, BudsClassic2x1WidgetProvider.class)).length > 0;
    }

    public static void updateAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids3 = mgr.getAppWidgetIds(new ComponentName(context, BudsClassicWidgetProvider.class));
        if (ids3 != null && ids3.length > 0) {
            RemoteViews rv3 = buildRemoteViews(context, false);
            mgr.updateAppWidget(ids3, rv3);
        }
        int[] ids2 = mgr.getAppWidgetIds(new ComponentName(context, BudsClassic2x1WidgetProvider.class));
        if (ids2 != null && ids2.length > 0) {
            RemoteViews rv2 = buildRemoteViews(context, true);
            mgr.updateAppWidget(ids2, rv2);
        }
    }

    public static RemoteViews buildRemoteViews(Context ctx) {
        return buildRemoteViews(ctx, false);
    }

    public static RemoteViews buildRemoteViews(Context ctx, boolean compact) {
        int layoutId = compact ? R.layout.widget_buds_classic_2x1 : R.layout.widget_buds_classic;
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), layoutId);
        SharedPreferences sp = Prefs.sp(ctx);

        boolean dark = Prefs.isDarkTheme(ctx);
        int material = sp.getInt(Prefs.KEY_MATERIAL, CardRenderer.STYLE_LIQUID);
        int opacityPct = sp.getInt(Prefs.KEY_OPACITY, material == CardRenderer.STYLE_CLASSIC ? 100 : 72);
        int radiusDp = sp.getInt(Prefs.KEY_RADIUS, 22);
        int smoothness = sp.getInt(Prefs.KEY_SMOOTHNESS, 60);
        boolean showAdaptive = sp.getBoolean(Prefs.KEY_SHOW_ADAPTIVE, false);

        boolean showAllIcons = sp.getBoolean(Prefs.KEY_SHOW_ALL_ICONS, false);
        boolean alwaysSplit = sp.getBoolean(Prefs.KEY_SPLIT_BATTERY, false);

        LinkState link = Prefs.link(ctx);
        String status = link.label;
        boolean connected = link == LinkState.LIVE;
        String name = Prefs.displayName(ctx, sp.getString(Prefs.KEY_DEVICE_NAME, "Galaxy Buds3 Pro"), compact);
        int batL = sp.getInt(Prefs.KEY_BAT_L, -1);
        int batR = sp.getInt(Prefs.KEY_BAT_R, -1);
        int batCase = sp.getInt(Prefs.KEY_BAT_CASE, -1);
        boolean chgL = sp.getBoolean(Prefs.KEY_CHG_L, false);
        boolean chgR = sp.getBoolean(Prefs.KEY_CHG_R, false);
        boolean chgCase = sp.getBoolean(Prefs.KEY_CHG_CASE, false);
        int noise = sp.getInt(Prefs.KEY_NOISE, 0);

        // Colors matching classic 6.1 day/night (slightly crisper on translucent glass)
        boolean translucent = material != CardRenderer.STYLE_CLASSIC && opacityPct < 65;
        int titleColor = dark ? 0xFFFAFAFF : (translucent ? 0xFF000000 : 0xFF0B0B0D);
        int batColor = dark ? 0xFFDADAE0 : (translucent ? 0xFF1F1F24 : 0xFF3A3A3E);
        int dividerColor = dark ? 0xFF787880 : 0xFF94949C;
        int chargingRes = dark ? R.drawable.ic_charging_dark : R.drawable.ic_charging_light;
        int trackRes = dark ? R.drawable.widget_track_dark : R.drawable.widget_track_light;
        int dotRes = dark ? R.drawable.widget_dot_dark : R.drawable.widget_dot_light;
        int inactiveIconTint = dark ? 0xFFC2C2CA : 0xFF636369;

        // Render dynamic card bitmap (live material + opacity + G2 continuous superellipse corner)
        Bitmap bgBmp = CardRenderer.renderCard(ctx, compact, material, dark, opacityPct, radiusDp, smoothness);
        rv.setImageViewBitmap(R.id.widget_bg, bgBmp);
        rv.setImageViewResource(R.id.slider_track, trackRes);
        rv.setInt(R.id.slider_track, "setImageAlpha", material == CardRenderer.STYLE_CLASSIC ? 255 : 185);

        // Device name
        rv.setTextViewText(R.id.tv_device_name, name);
        rv.setTextColor(R.id.tv_device_name, titleColor);

        // Charging icons & text colors
        rv.setImageViewResource(R.id.iv_charge_l, chargingRes);
        rv.setImageViewResource(R.id.iv_charge_r, chargingRes);
        rv.setImageViewResource(R.id.iv_charge_case, chargingRes);
        rv.setTextColor(R.id.tv_bat_l, batColor);
        rv.setTextColor(R.id.tv_bat_r, batColor);
        rv.setTextColor(R.id.tv_bat_case, batColor);
        rv.setTextColor(R.id.tv_divider, dividerColor);
        rv.setTextColor(R.id.tv_status, batColor);

        // Battery display (6.1 exact style!)
        if (!connected || (batL < 0 && batR < 0 && batCase < 0)) {
            setBatteryViewsVisible(rv, false, false, false);
            rv.setViewVisibility(R.id.tv_status, View.VISIBLE);
            rv.setTextViewText(R.id.tv_status, connected ? "等待电量…" : status);
        } else {
            rv.setViewVisibility(R.id.tv_status, View.GONE);
            boolean hasL = batL >= 0;
            boolean hasR = batR >= 0;
            boolean canMerge = !alwaysSplit && hasL && hasR && Math.abs(batL - batR) <= 15 && (chgL == chgR);

            if (canMerge) {
                int displayBat = Math.min(batL, batR);
                rv.setViewVisibility(R.id.tv_bat_l, View.VISIBLE);
                rv.setViewVisibility(R.id.tv_bat_r, View.VISIBLE);
                rv.setViewVisibility(R.id.iv_charge_l, chgL ? View.VISIBLE : View.GONE);
                rv.setViewVisibility(R.id.iv_charge_r, View.GONE);
                rv.setTextViewText(R.id.tv_bat_l, compact ? "L·" : "L · ");
                rv.setTextViewText(R.id.tv_bat_r, "R" + displayBat + "%");
            } else {
                rv.setViewVisibility(R.id.tv_bat_l, hasL ? View.VISIBLE : View.GONE);
                rv.setViewVisibility(R.id.iv_charge_l, (hasL && chgL) ? View.VISIBLE : View.GONE);
                if (hasL) {
                    String lSep = compact ? "·" : " · ";
                    rv.setTextViewText(R.id.tv_bat_l, "L" + (compact ? "" : " ") + batL + "%" + (hasR ? lSep : ""));
                }

                rv.setViewVisibility(R.id.tv_bat_r, hasR ? View.VISIBLE : View.GONE);
                rv.setViewVisibility(R.id.iv_charge_r, (hasR && chgR) ? View.VISIBLE : View.GONE);
                if (hasR) {
                    rv.setTextViewText(R.id.tv_bat_r, "R" + (compact ? "" : " ") + batR + "%");
                }
            }

            boolean showCase = batCase >= 0;
            boolean showDivider = (hasL || hasR) && showCase;
            rv.setViewVisibility(R.id.tv_divider, showDivider ? View.VISIBLE : View.GONE);
            rv.setViewVisibility(R.id.iv_charge_case, (showCase && chgCase) ? View.VISIBLE : View.GONE);
            rv.setViewVisibility(R.id.tv_bat_case, showCase ? View.VISIBLE : View.GONE);
            if (showCase) {
                String caseLabel = compact ? ctx.getString(R.string.cradle_short) : ctx.getString(R.string.cradle) + " ";
                rv.setTextViewText(R.id.tv_bat_case, caseLabel + batCase + "%");
            }
        }

        // Slider slot states:
        // Default 3 slots: Off(0) | Ambient(2) | ANC(1)
        // Optional 4 slots: Off(0) | Ambient(2) | Adaptive(3) | ANC(1)
        showAdaptive |= connected && noise == 3;
        rv.setViewVisibility(R.id.btn_adaptive, showAdaptive ? View.VISIBLE : View.GONE);
        applySlot(rv, 0, noise, connected, showAllIcons, dotRes, inactiveIconTint,
                R.id.dot_off, R.id.bg_off, R.id.ic_off);
        applySlot(rv, 2, noise, connected, showAllIcons, dotRes, inactiveIconTint,
                R.id.dot_ambient, R.id.bg_ambient, R.id.ic_ambient);
        if (showAdaptive) {
            applySlot(rv, 3, noise, connected, showAllIcons, dotRes, inactiveIconTint,
                    R.id.dot_adaptive, R.id.bg_adaptive, R.id.ic_adaptive);
        }
        applySlot(rv, 1, noise, connected, showAllIcons, dotRes, inactiveIconTint,
                R.id.dot_anc, R.id.bg_anc, R.id.ic_anc);

        // Bind click PendingIntents
        rv.setOnClickPendingIntent(R.id.widget_header, openAppIntent(ctx));
        PendingIntent retry = openAppIntent(ctx);
        rv.setOnClickPendingIntent(R.id.btn_off, connected ? modeIntent(ctx, 0, 100) : retry);
        rv.setOnClickPendingIntent(R.id.btn_adaptive, connected ? modeIntent(ctx, 3, 103) : retry);
        rv.setOnClickPendingIntent(R.id.btn_ambient, connected ? modeIntent(ctx, 2, 102) : retry);
        rv.setOnClickPendingIntent(R.id.btn_anc, connected ? modeIntent(ctx, 1, 101) : retry);

        return rv;
    }

    private static void setBatteryViewsVisible(RemoteViews rv, boolean l, boolean r, boolean c) {
        rv.setViewVisibility(R.id.iv_charge_l, l ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.tv_bat_l, l ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.iv_charge_r, r ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.tv_bat_r, r ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.tv_divider, c ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.iv_charge_case, c ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.tv_bat_case, c ? View.VISIBLE : View.GONE);
    }

    private static void applySlot(
            RemoteViews rv,
            int slotMode,
            int currentMode,
            boolean connected,
            boolean showAllIcons,
            int dotRes,
            int inactiveIconTint,
            int dotId,
            int bgId,
            int icId
    ) {
        rv.setImageViewResource(dotId, dotRes);
        boolean active = connected && (currentMode == slotMode);
        if (active) {
            rv.setViewVisibility(dotId, View.INVISIBLE);
            rv.setViewVisibility(bgId, View.VISIBLE);
            rv.setViewVisibility(icId, View.VISIBLE);
            rv.setInt(icId, "setColorFilter", 0xFFFFFFFF);
            rv.setInt(icId, "setImageAlpha", 255);
        } else if (showAllIcons) {
            rv.setViewVisibility(dotId, View.INVISIBLE);
            rv.setViewVisibility(bgId, View.INVISIBLE);
            rv.setViewVisibility(icId, View.VISIBLE);
            rv.setInt(icId, "setColorFilter", inactiveIconTint);
            rv.setInt(icId, "setImageAlpha", connected ? 220 : 120);
        } else {
            rv.setViewVisibility(dotId, View.VISIBLE);
            rv.setViewVisibility(bgId, View.INVISIBLE);
            rv.setViewVisibility(icId, View.INVISIBLE);
            rv.setInt(dotId, "setImageAlpha", connected ? 255 : 130);
        }
    }

    private static PendingIntent modeIntent(Context ctx, int mode, int reqCode) {
        Intent i = new Intent(ctx, BudsClassicWidgetProvider.class);
        i.setAction(Prefs.ACTION_SET_MODE);
        i.putExtra(Prefs.EXTRA_MODE, mode);
        return PendingIntent.getBroadcast(
                ctx,
                reqCode,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static PendingIntent openAppIntent(Context ctx) {
        Intent launch = Prefs.wearable(ctx);
        if (launch == null) launch = new Intent(ctx, MainActivity.class);
        return PendingIntent.getActivity(ctx, 201, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
