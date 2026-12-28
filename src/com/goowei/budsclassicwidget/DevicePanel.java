package com.goowei.budsclassicwidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.TextUtils;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class DevicePanel extends LinearLayout {
    private static final int[] MODES = {0, 2, 3, 1};
    private static final int[] ICONS = {R.drawable.ic_off,R.drawable.ic_ambient,R.drawable.ic_adapt,R.drawable.ic_cancel};
    private static final String[] LABELS = {"关闭","环境音","自适应","降噪"};
    private static final String[] CELLS = {"左耳","右耳","充电盒"};
    private final boolean dark;
    private final int ink, muted, surface, quiet, accent;
    private final TextView name, status, feedback, history, open;
    private final View dot;
    private final ImageView refresh, buds;
    private final LinearLayout batteries;
    private final TextView[] captions = new TextView[3], values = new TextView[3], labels = new TextView[4];
    private final View[] fills = new View[3], controls = new View[4];
    private final ImageView[] symbols = new ImageView[4];
    private boolean syncing;

    DevicePanel(Context ctx, boolean dark) {
        super(ctx);
        this.dark = dark;
        ink = dark ? 0xfff3f6ff : 0xff14213b;
        muted = dark ? 0xffa9b7d0 : 0xff576985;
        accent = dark ? 0xff95b7ff : 0xff265ecf;
        surface = dark ? 0xff171e2b : 0xffffffff;
        quiet = dark ? 0xff263148 : 0xffedf2fb;
        setOrientation(VERTICAL);
        LinearLayout header = row();
        LinearLayout title = column();
        name = label("",25,ink,true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setAutoSizeTextTypeUniformWithConfiguration(16,25,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        title.addView(name,new LayoutParams(-1,dp(36)));
        LinearLayout meta = row();
        dot = new View(ctx);
        meta.addView(dot,new LayoutParams(dp(7),dp(7)));
        status = label("",13,muted,false);
        status.setPadding(dp(7),0,0,0);
        meta.addView(status);
        title.addView(meta);
        header.addView(title,new LayoutParams(0,-2,1));
        refresh = icon(R.drawable.ic_refresh,ink,12);
        refresh.setBackground(pressable(surface,24));
        refresh.setContentDescription("同步耳机状态");
        refresh.setOnClickListener(v -> {
            if (syncing) return;
            syncing = true;
            refresh.animate().rotationBy(360).setDuration(550).start();
            status.setText("正在同步…");
            Prefs.requestSync(ctx);
            postDelayed(() -> { if (syncing) update(); }, 4200);
        });
        header.addView(refresh,new LayoutParams(dp(48),dp(48)));
        addView(header,space(0,18));

        LinearLayout card = column();
        card.setBackground(round(surface,26));
        card.setClipToOutline(true);
        FrameLayout stage = new FrameLayout(ctx);
        stage.addView(new SoundArt(ctx,dark,false),new FrameLayout.LayoutParams(-1,-1));
        buds = new ImageView(ctx);
        buds.setScaleType(ImageView.ScaleType.FIT_CENTER);
        stage.addView(buds,new FrameLayout.LayoutParams(-1,-1));
        int height = Math.min(250, Math.max(166,(int)(getResources().getConfiguration().screenHeightDp * .28f)));
        card.addView(stage,new LayoutParams(-1,dp(height)));
        batteries = row();
        batteries.setPadding(dp(10),0,dp(10),dp(22));
        for (int i=0;i<3;i++) {
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            captions[i] = label(CELLS[i],13,muted,false);
            captions[i].setGravity(Gravity.CENTER);
            values[i] = label("",24,ink,true);
            values[i].setGravity(Gravity.CENTER);
            col.addView(captions[i]);
            col.addView(values[i]);
            LinearLayout bar = row();
            bar.setBackground(round(quiet,4));
            bar.setWeightSum(100f);
            fills[i] = new View(ctx);
            bar.addView(fills[i],new LayoutParams(0,-1,1));
            LayoutParams bp = new LayoutParams(-1,dp(5));
            bp.setMargins(dp(14),dp(10),dp(14),0);
            col.addView(bar,bp);
            batteries.addView(col,new LayoutParams(0,-2,1));
        }
        card.addView(batteries);
        history = label("",14,muted,false);
        history.setGravity(Gravity.CENTER);
        history.setPadding(dp(12),0,dp(12),dp(22));
        card.addView(history);
        addView(card,space(0,16));

        LinearLayout modes = column();
        modes.setPadding(dp(12),dp(17),dp(12),dp(18));
        modes.setBackground(round(surface,24));
        TextView heading = label("噪声控制",17,ink,true);
        heading.setPadding(dp(8),0,dp(8),dp(16));
        modes.addView(heading);
        feedback = label("",13,accent,false);
        LinearLayout options = row();
        for (int i=0;i<4;i++) {
            int mode = MODES[i];
            LinearLayout button = column();
            button.setGravity(Gravity.CENTER_HORIZONTAL);
            symbols[i] = icon(ICONS[i],muted,13);
            button.addView(symbols[i],new LayoutParams(dp(52),dp(52)));
            labels[i] = label(LABELS[i],13,ink,false);
            labels[i].setGravity(Gravity.CENTER);
            labels[i].setPadding(0,dp(8),0,0);
            button.addView(labels[i]);
            button.setContentDescription(LABELS[i]);
            button.setBackground(pressable(0,18));
            button.setOnClickListener(v -> {
                if (Prefs.link(ctx) != LinkState.LIVE) return;
                SharedPreferences p = Prefs.sp(ctx);
                if (!p.getBoolean(Prefs.KEY_PENDING,false) && mode == p.getInt(Prefs.KEY_NOISE,-1)) return;
                feedback.setVisibility(VISIBLE);
                feedback.setText("正在切换到" + Prefs.modeLabel(mode) + "…");
                Prefs.sendModeCommand(ctx,mode);
            });
            controls[i] = button;
            options.addView(button,new LayoutParams(0,-2,1));
        }
        modes.addView(options);
        feedback.setGravity(Gravity.CENTER);
        feedback.setPadding(0,dp(10),0,0);
        feedback.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        modes.addView(feedback,new LayoutParams(-1,-2));
        addView(modes,space(0,18));

        open = label("打开智能穿戴",15,ink,true);
        open.setGravity(Gravity.CENTER);
        open.setMinHeight(dp(52));
        open.setPadding(dp(20),dp(10),dp(20),dp(10));
        open.setBackground(pressable(dark ? 0xff2c4163 : 0xffe2ebff,18));
        open.setTextColor(accent);
        open.setOnClickListener(v -> Prefs.sendOpenCommand(ctx));
        addView(open,space(0,4));
    }

    void update() {
        Context ctx=getContext();
        SharedPreferences p=Prefs.sp(ctx);
        LinkState link=Prefs.link(ctx);
        boolean live=link==LinkState.LIVE;
        syncing=false;
        name.setText(Prefs.displayName(ctx,p.getString(Prefs.KEY_DEVICE_NAME,null),false));
        boolean silver=p.getBoolean("silver_buds",true);
        buds.setImageResource(silver ? R.drawable.buds_silver : R.drawable.buds_white);
        dot.setBackground(round(live ? 0xff10b981 : 0xff94a2b7,6));
        String time = new SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(new Date(p.getLong(Prefs.KEY_LAST_TS,0)));
        status.setText(live ? "已连接   ·   " + time + " 同步" :
                link == LinkState.RETRY ? "插件未响应" : link.label);
        int[] levels={p.getInt(Prefs.KEY_BAT_L,-1),p.getInt(Prefs.KEY_BAT_R,-1),p.getInt(Prefs.KEY_BAT_CASE,-1)};
        boolean[] charging={p.getBoolean(Prefs.KEY_CHG_L,false),p.getBoolean(Prefs.KEY_CHG_R,false),p.getBoolean(Prefs.KEY_CHG_CASE,false)};
        boolean data=live && (levels[0]>=0 || levels[1]>=0 || levels[2]>=0);
        batteries.setVisibility(data ? VISIBLE : GONE);
        history.setVisibility(data ? GONE : VISIBLE);
        String previous=live ? "" : BatteryMonitor.history(ctx).trim();
        history.setText(live ? "正在读取电量…" : previous.isEmpty() ? "打开充电盒，等待耳机连接" : previous);
        for (int i=0;i<3;i++) {
            int n=levels[i];
            captions[i].setText(CELLS[i] + (charging[i] && n>=0 ? " · 充电" : ""));
            values[i].setText(n<0 ? "—" : n+"%");
            fills[i].setLayoutParams(new LayoutParams(0,-1,Math.max(0,n)));
            fills[i].setBackground(round(charging[i] ? 0xff12b785 : n<=20 ? 0xffe47036 : 0xff447cfa,4));
        }
        int mode=p.getInt(Prefs.KEY_NOISE,-1);
        for(int i=0;i<4;i++){
            boolean active=live && MODES[i]==mode;
            controls[i].setSelected(active);
            controls[i].setEnabled(live);
            controls[i].setAlpha(live ? 1f : .47f);
            symbols[i].setBackground(round(active ? 0xff326bea : quiet,28));
            symbols[i].setColorFilter(active ? 0xffffffff : muted);
            labels[i].setTextColor(active ? accent : ink);
            labels[i].setTypeface(null,active ? Typeface.BOLD : Typeface.NORMAL);
        }
        String info = p.getBoolean(Prefs.KEY_PENDING,false) ? "正在等待耳机确认…" :
                Prefs.feedback(p.getString(Prefs.KEY_LAST_SOURCE,""));
        feedback.setText(info);
        feedback.setVisibility(live && info != null ? VISIBLE : GONE);
        open.setText(link==LinkState.RETRY ? "打开智能穿戴重连" : "打开智能穿戴");
    }

    private LinearLayout column() { LinearLayout v=new LinearLayout(getContext()); v.setOrientation(VERTICAL); return v; }
    private LinearLayout row() { LinearLayout v=new LinearLayout(getContext()); v.setGravity(Gravity.CENTER_VERTICAL); return v; }
    private TextView label(String text,int size,int color,boolean bold) {
        TextView v=new TextView(getContext()); v.setText(text); v.setTextColor(color); v.setTextSize(size);
        if (bold) v.setTypeface(null,Typeface.BOLD);
        return v;
    }
    private ImageView icon(int res,int color,int padding) {
        ImageView v=new ImageView(getContext()); v.setImageResource(res); v.setColorFilter(color);
        int p=dp(padding); v.setPadding(p,p,p,p); return v;
    }
    private GradientDrawable round(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private android.graphics.drawable.Drawable pressable(int color,int radius) {
        return new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x303f7cff), round(color,radius),
                round(0xffffffff,radius));
    }
    private LayoutParams space(int top,int bottom) {
        LayoutParams lp=new LayoutParams(-1,-2); lp.setMargins(0,dp(top),0,dp(bottom)); return lp;
    }
    private int dp(int v){ return Math.round(v*getResources().getDisplayMetrics().density); }
}
