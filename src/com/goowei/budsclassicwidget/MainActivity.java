package com.goowei.budsclassicwidget;

import android.app.Activity;
import android.Manifest;
import android.os.Build;
import android.provider.Settings;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private DevicePanel device;
    private final ScrollView[] tabs = new ScrollView[3];
    private final TextView[] nav = new TextView[3];
    private int currentTab;
    private Button addWidget;
    private TextView mStatusView;
    private Switch alertSwitch;
    private boolean updatingSwitch;
    private TextView mHyperCapsView;
    private FrameLayout mPreviewHost;
    private TextView mOpLabel;
    private TextView mRadLabel;
    private SeekBar mOpBar;
    private boolean mPreviewCompact = false;
    private int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;

    private TextView[] mMaterialChips = new TextView[4];
    private TextView[] mThemeChips = new TextView[3];
    private TextView mSizeChip3x1;
    private TextView mSizeChip2x1;

    private boolean mDark;
    private int mTextMain;
    private int mTextSub;
    private int mChipIdleBg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        if (intent != null && intent.getExtras() != null) {
            mAppWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
            );
        }

        mDark = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int pageBg = mDark ? 0xff0e1420 : 0xfff2f5fb;
        int cardBg = mDark ? 0xff171e2b : 0xFFFFFFFF;
        mTextMain = mDark ? 0xFFF5F5FA : 0xff14213b;
        mTextSub = mDark ? 0xFF9C9CA6 : 0xff596984;
        mChipIdleBg = mDark ? 0xFF282830 : 0xFFECEEF4;

        if (getActionBar()!=null) getActionBar().hide();
        SharedPreferences sp = Prefs.sp(this);
        boolean config = mAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID;
        if (config) {
            android.appwidget.AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(mAppWidgetId);
            mPreviewCompact = info != null && info.provider.getClassName().equals(BudsClassic2x1WidgetProvider.class.getName());
            setResult(RESULT_CANCELED);
        } else {
            mPreviewCompact = sp.getBoolean("compact_preview",false);
        }
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(pageBg);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            shell.setOnApplyWindowInsetsListener((view,insets) -> {
                android.graphics.Insets gaps = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
                view.setPadding(gaps.left,gaps.top,gaps.right,gaps.bottom);
                return insets;
            });
        }
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(pageBg);
        getWindow().getDecorView().setSystemUiVisibility(mDark ? 0 :
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        FrameLayout pages = new FrameLayout(this);
        shell.addView(pages,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout home = page(pages,0);
        device = new DevicePanel(this,mDark);
        home.addView(device);
        LinearLayout root = page(pages,1);
        LinearLayout settings = page(pages,2);
        ScrollView scroll = tabs[1];
        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0,0,0,dp(14));
        TextView title = heading(config ? "配置小组件" : "桌面小组件");
        title.setSingleLine(true);
        title.setAutoSizeTextTypeUniformWithConfiguration(16,25,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        topBar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        mSizeChip3x1 = makeChip("3×1");
        mSizeChip2x1 = makeChip("2×1");
        mSizeChip3x1.setOnClickListener(v -> selectSize(false));
        mSizeChip2x1.setOnClickListener(v -> selectSize(true));
        if (!config) {
            topBar.addView(mSizeChip3x1,dp(56),dp(44));
            LinearLayout.LayoutParams sizeParams = new LinearLayout.LayoutParams(dp(56),dp(44));
            sizeParams.setMarginStart(dp(6));
            topBar.addView(mSizeChip2x1,sizeParams);
        }
        root.addView(topBar);
        FrameLayout stage = new FrameLayout(this);
        GradientDrawable stageBg = new GradientDrawable();
        stageBg.setColor(0xff4569bd);
        stageBg.setCornerRadius(dp(24));
        stage.setBackground(stageBg);
        stage.setClipToOutline(true);
        stage.addView(new SoundArt(this,mDark,true),new FrameLayout.LayoutParams(-1,-1));
        mPreviewHost = new FrameLayout(this);
        stage.addView(mPreviewHost,new FrameLayout.LayoutParams(dp(252),dp(78),Gravity.CENTER));
        root.addView(stage,new LinearLayout.LayoutParams(-1,dp(148)));
        addWidget = makeButton("",0xff326bea,Color.WHITE);
        addWidget.setOnClickListener(v -> {
            if (config) {
                BudsClassicWidgetProvider.updateAll(this);
                Prefs.requestSync(this);
                setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,mAppWidgetId));
                finish();
            } else requestPin(mPreviewCompact);
        });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(-1,dp(50));
        addParams.setMargins(0,dp(12),0,dp(16));
        root.addView(addWidget,addParams);
        mHyperCapsView = makeLabel("",mTextSub);

        // Material & Theme Card
        LinearLayout matCard = makeCard(cardBg);
        matCard.addView(makeSectionTitle("材质与主题", mTextMain));

        LinearLayout matRow = new LinearLayout(this);
        matRow.setOrientation(LinearLayout.HORIZONTAL);
        matRow.setPadding(0, dp(10), 0, dp(4));
        String[] matLabels = {"经典", "毛玻璃", "液态玻璃", "透明"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView chip = makeChip(matLabels[i]);
            chip.setOnClickListener(v -> {
                if (sp.getInt(Prefs.KEY_MATERIAL, CardRenderer.STYLE_LIQUID)==idx) return;
                int defOp = (idx == CardRenderer.STYLE_CLASSIC) ? 100
                        : (idx == CardRenderer.STYLE_FROSTED ? 76
                        : (idx == CardRenderer.STYLE_LIQUID ? 68 : 48));
                defOp=sp.getInt("opacity_style_"+idx,defOp);
                sp.edit().putInt("opacity_style_"+sp.getInt(Prefs.KEY_MATERIAL, CardRenderer.STYLE_LIQUID),
                        mOpBar.getProgress()).putInt(Prefs.KEY_MATERIAL, idx).putInt(Prefs.KEY_OPACITY, defOp).apply();
                if (mOpBar != null) mOpBar.setProgress(defOp);
                updateMaterialChips(sp.getInt(Prefs.KEY_MATERIAL, CardRenderer.STYLE_LIQUID));
                refreshPreview();
                BudsClassicWidgetProvider.updateAll(this);
            });
            mMaterialChips[i] = chip;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(44), 1f);
            if (i < 3) lp.setMarginEnd(dp(6));
            matRow.addView(chip, lp);
        }
        matCard.addView(matRow);

        TextView themeSub = makeLabel("小组件主题", mTextSub);
        matCard.addView(themeSub);
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] themeLabels = {"跟随系统", "浅色", "深色"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView chip = makeChip(themeLabels[i]);
            chip.setOnClickListener(v -> {
                sp.edit().putInt(Prefs.KEY_THEME, idx).apply();
                updateThemeChips(idx);
                refreshPreview();
                BudsClassicWidgetProvider.updateAll(this);
            });
            mThemeChips[i] = chip;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(44), 1f);
            if (i < 2) lp.setMarginEnd(dp(6));
            themeRow.addView(chip, lp);
        }
        matCard.addView(themeRow);

        // Opacity live slider
        int curMat = sp.getInt(Prefs.KEY_MATERIAL, CardRenderer.STYLE_LIQUID);
        int curOp = sp.getInt(Prefs.KEY_OPACITY, curMat == CardRenderer.STYLE_CLASSIC ? 100 : 72);
        mOpLabel = makeLabel("背景不透明度：" + curOp + "%", mTextSub);
        matCard.addView(mOpLabel);
        mOpBar = new SeekBar(this);
        mOpBar.setMax(100);
        mOpBar.setProgress(curOp);
        mOpBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                mOpLabel.setText("背景不透明度：" + p + "%");
                if (fromUser) {
                    sp.edit().putInt(Prefs.KEY_OPACITY, p).apply();
                    refreshPreview();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                BudsClassicWidgetProvider.updateAll(MainActivity.this);
            }
        });
        matCard.addView(mOpBar);

        // Corner radius live slider
        int curRad = sp.getInt(Prefs.KEY_RADIUS, 22);
        mRadLabel = makeLabel("圆角大小：" + curRad + " dp", mTextSub);
        matCard.addView(mRadLabel);
        SeekBar radBar = new SeekBar(this);
        radBar.setMax(36);
        radBar.setProgress(curRad);
        radBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                mRadLabel.setText("圆角大小：" + p + " dp");
                if (fromUser) {
                    sp.edit().putInt(Prefs.KEY_RADIUS, p).apply();
                    refreshPreview();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                BudsClassicWidgetProvider.updateAll(MainActivity.this);
            }
        });
        matCard.addView(radBar);

        // G2 Continuous Curvature / Superellipse smoothness slider (Xiaomi Logo n=3 / Apple n=4)
        int curSmooth = sp.getInt(Prefs.KEY_SMOOTHNESS, 60);
        TextView smoothLabel = makeLabel("圆角平滑度  " + curSmooth + "%", mTextSub);
        matCard.addView(smoothLabel);
        SeekBar smoothBar = new SeekBar(this);
        smoothBar.setMax(100);
        smoothBar.setProgress(curSmooth);
        smoothBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                smoothLabel.setText("圆角平滑度  " + p + "%");
                if (fromUser) {
                    sp.edit().putInt(Prefs.KEY_SMOOTHNESS, p).apply();
                    refreshPreview();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                BudsClassicWidgetProvider.updateAll(MainActivity.this);
            }
        });
        matCard.addView(smoothBar);

        // Xiaomi HyperOS native GPU blur preview test controls (Option A — safe inside MainActivity)
        LinearLayout advanced = new LinearLayout(this);
        advanced.setOrientation(LinearLayout.VERTICAL);
        advanced.setVisibility(View.GONE);
        Button expand = makeButton("实验性预览设置  ＋",mChipIdleBg,mTextMain);
        expand.setOnClickListener(v -> {
            boolean visible=advanced.getVisibility()==View.VISIBLE;
            advanced.setVisibility(visible ? View.GONE : View.VISIBLE);
            expand.setText(visible ? "实验性预览设置  ＋" : "收起预览设置  −");
        });
        matCard.addView(expand,new LinearLayout.LayoutParams(-1,dp(46)));
        matCard.addView(advanced);
        advanced.addView(makeLabel("仅影响应用内预览，桌面小组件使用模拟材质。", mTextSub));
        boolean curNativeBlur = sp.getBoolean(Prefs.KEY_NATIVE_BLUR_PREVIEW, true);
        advanced.addView(makeSwitch("小米原生模糊", curNativeBlur, checked -> {
            sp.edit().putBoolean(Prefs.KEY_NATIVE_BLUR_PREVIEW, checked).apply();
            refreshPreview();
        }));

        int curBlurR = sp.getInt(Prefs.KEY_NATIVE_BLUR_RADIUS, 90);
        TextView blurLabel = makeLabel("原生模糊半径：" + curBlurR + " px", mTextSub);
        advanced.addView(blurLabel);
        SeekBar blurBar = new SeekBar(this);
        blurBar.setMax(200);
        blurBar.setProgress(curBlurR);
        blurBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                blurLabel.setText("原生模糊半径：" + p + " px");
                if (fromUser) {
                    sp.edit().putInt(Prefs.KEY_NATIVE_BLUR_RADIUS, p).apply();
                    refreshPreview();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        advanced.addView(blurBar);
        advanced.addView(mHyperCapsView);
        root.addView(matCard, cardLp());

        // Layout & Control Options Card
        LinearLayout optCard = makeCard(cardBg);
        optCard.addView(makeSectionTitle("显示与控制", mTextMain));

        optCard.addView(makeSwitch("始终显示自适应模式",
                sp.getBoolean(Prefs.KEY_SHOW_ADAPTIVE, false), checked -> {
                    sp.edit().putBoolean(Prefs.KEY_SHOW_ADAPTIVE, checked).apply();
                    refreshPreview();
                    BudsClassicWidgetProvider.updateAll(this);
                }));
        optCard.addView(makeSwitch("用图标代替模式圆点",
                sp.getBoolean(Prefs.KEY_SHOW_ALL_ICONS, false), checked -> {
                    sp.edit().putBoolean(Prefs.KEY_SHOW_ALL_ICONS, checked).apply();
                    refreshPreview();
                    BudsClassicWidgetProvider.updateAll(this);
                }));
        optCard.addView(makeSwitch("始终分开显示左右耳电量",
                sp.getBoolean(Prefs.KEY_SPLIT_BATTERY, false), checked -> {
                    sp.edit().putBoolean(Prefs.KEY_SPLIT_BATTERY, checked).apply();
                    refreshPreview();
                    BudsClassicWidgetProvider.updateAll(this);
                }));
        optCard.addView(makeSwitch("3×1 隐藏设备编号",
                sp.getBoolean(Prefs.KEY_STRIP_SUFFIX, false), checked -> {
                    sp.edit().putBoolean(Prefs.KEY_STRIP_SUFFIX, checked).apply();
                    refreshPreview();
                    BudsClassicWidgetProvider.updateAll(this);
                }));
        root.addView(optCard, cardLp());

        settings.addView(heading("设置"),cardLp());
        LinearLayout appearance = makeCard(cardBg);
        appearance.addView(makeSectionTitle("首页耳机颜色",mTextMain));
        LinearLayout finishes = new LinearLayout(this);
        TextView silver = makeChip("银色"), white = makeChip("白色");
        View.OnClickListener selectFinish = v -> {
            boolean selected = v==silver;
            sp.edit().putBoolean("silver_buds",selected).apply();
            styleChip(silver,selected);
            styleChip(white,!selected);
            device.update();
        };
        boolean silverSelected = sp.getBoolean("silver_buds",true);
        silver.setOnClickListener(selectFinish);
        white.setOnClickListener(selectFinish);
        styleChip(silver,silverSelected);
        styleChip(white,!silverSelected);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0,dp(44),1);
        left.setMarginEnd(dp(8));
        finishes.addView(silver,left);
        finishes.addView(white,new LinearLayout.LayoutParams(0,dp(44),1));
        finishes.setPadding(0,dp(12),0,0);
        appearance.addView(finishes);
        settings.addView(appearance,cardLp());

        LinearLayout tools = makeCard(cardBg);
        tools.addView(makeSectionTitle("快捷降噪与电量提醒", mTextMain));
        Button tile = makeButton("添加「Buds 降噪」到控制中心", mChipIdleBg, mTextMain);
        tile.setOnClickListener(v -> NoiseTile.add(this));
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(-1, dp(48));
        tileParams.topMargin = dp(12);
        tools.addView(tile, tileParams);
        tools.addView(makeSwitch("快捷开关在降噪和环境音之间切换",
                sp.getBoolean(NoiseTile.AMBIENT, false), checked ->
                        sp.edit().putBoolean(NoiseTile.AMBIENT, checked).apply()));
        tools.addView(makeLabel("默认切换降噪和关闭。耳机未连接时，点开关可打开智能穿戴。", mTextSub));
        alertSwitch = makeSwitch("耳机或充电盒电量 ≤ 20% 时提醒",
                sp.getBoolean(BatteryMonitor.ENABLED, false) && BatteryMonitor.allowed(this),
                this::setBatteryAlert);
        tools.addView(alertSwitch);
        tools.addView(makeLabel("左右耳和充电盒分别提醒。充电时静音，充到 30% 后可再次提醒。", mTextSub));
        settings.addView(tools,cardLp());
        LinearLayout actCard = makeCard(cardBg);
        actCard.addView(makeSectionTitle("连接详情",mTextMain));
        mStatusView = makeLabel("",mTextSub);
        mStatusView.setLineSpacing(dp(4),1f);
        actCard.addView(mStatusView);
        Button sync = makeButton("重新同步",mChipIdleBg,mTextMain);
        sync.setOnClickListener(v -> {
            mStatusView.setText("正在同步…");
            Prefs.requestSync(this);
        });
        LinearLayout.LayoutParams syncParams = new LinearLayout.LayoutParams(-1,dp(48));
        syncParams.topMargin = dp(10);
        actCard.addView(sync,syncParams);
        settings.addView(actCard,cardLp());
        TextView version = makeLabel("Buds 经典小组件   1.8.0",mTextSub);
        version.setGravity(Gravity.CENTER);
        settings.addView(version);
        if (!config) {
            LinearLayout bottom = new LinearLayout(this);
            bottom.setPadding(dp(8),dp(4),dp(8),dp(4));
            bottom.setBackgroundColor(cardBg);
            String[] names={"耳机","小组件","设置"};
            int[] icons={R.drawable.ic_buds_tile,R.drawable.ic_panels,R.drawable.ic_settings};
            for(int i=0;i<3;i++) {
                int index=i;
                TextView tab=makeChip(names[i]);
                tab.setTextSize(12);
                android.graphics.drawable.Drawable icon = getDrawable(icons[i]).mutate();
                icon.setBounds(0,0,dp(24),dp(24));
                tab.setCompoundDrawables(null,icon,null,null);
                tab.setCompoundDrawablePadding(dp(3));
                tab.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                tab.setPadding(0,dp(6),0,0);
                tab.setOnClickListener(v -> showTab(index));
                nav[i]=tab;
                bottom.addView(tab,new LinearLayout.LayoutParams(0,dp(58),1));
            }
            shell.addView(bottom);
        }
        setContentView(shell);
        updateSizeChips();
        updateMaterialChips(curMat);
        updateThemeChips(sp.getInt(Prefs.KEY_THEME, 0));
        int startPage = savedInstanceState == null ? intent.getIntExtra("page",0) : savedInstanceState.getInt("tab",0);
        showTab(config ? 1 : startPage);
        refreshStatusText();

        String pin = intent != null ? intent.getStringExtra("pin_widget") : null;
        if ("3x1".equals(pin)) {
            scroll.postDelayed(() -> requestPin(false), 300);
        } else if ("2x1".equals(pin)) {
            scroll.postDelayed(() -> requestPin(true), 300);
        }
    }

    private LinearLayout page(FrameLayout pages, int index) {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad=dp(18);
        content.setPadding(pad,dp(18),pad,dp(20));
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        tabs[index]=scroll;
        pages.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        return content;
    }

    private TextView heading(String text) {
        TextView v=makeSectionTitle(text,mTextMain);
        v.setTextSize(25);
        return v;
    }

    private void selectSize(boolean compact) {
        mPreviewCompact=compact;
        Prefs.sp(this).edit().putBoolean("compact_preview",compact).apply();
        updateSizeChips();
        refreshPreview();
    }

    private void showTab(int tab) {
        currentTab=tab<0 || tab>=tabs.length ? 0 : tab;
        for(int i=0;i<tabs.length;i++){
            boolean selected=currentTab==i;
            tabs[i].setVisibility(selected ? View.VISIBLE : View.GONE);
            if (nav[i]==null) continue;
            int color=selected ? (mDark ? 0xff98bbff : 0xff245ed3) : mTextSub;
            nav[i].setSelected(selected);
            nav[i].setTextColor(color);
            nav[i].getCompoundDrawables()[1].setTint(color);
            nav[i].setTypeface(null,selected ? Typeface.BOLD : Typeface.NORMAL);
        }
        if (currentTab==1) refreshPreview();
        if (currentTab==0) device.update();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab",currentTab);
        super.onSaveInstanceState(state);
    }

    // A settings preview must never send a command to the actual earbuds.
    private void disablePreviewClicks(View view) {
        view.setOnClickListener(null);
        view.setClickable(false);
        if(view instanceof ViewGroup) {
            ViewGroup children=(ViewGroup)view;
            for(int i=0;i<children.getChildCount();i++) disablePreviewClicks(children.getChildAt(i));
        }
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener stateListener = (prefs, key) -> {
        if (Prefs.KEY_ELAPSED.equals(key)) {
            refreshStatusText();
            refreshPreview();
        }
    };

    private void showAlertSetting() {
        updatingSwitch = true;
        alertSwitch.setChecked(Prefs.sp(this).getBoolean(BatteryMonitor.ENABLED, false)
                && BatteryMonitor.allowed(this));
        updatingSwitch = false;
    }

    private void setBatteryAlert(boolean enabled) {
        if (updatingSwitch) return;
        if (!enabled || BatteryMonitor.allowed(this)) {
            BatteryMonitor.enable(this, enabled);
            return;
        }
        showAlertSetting();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
                && (!Prefs.sp(this).getBoolean("asked_notifications", false)
                || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
            Prefs.sp(this).edit().putBoolean("asked_notifications", true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 88);
        } else {
            Intent settings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            Toast.makeText(this, "请允许通知后再开启低电量提醒", Toast.LENGTH_LONG).show();
            if (settings.resolveActivity(getPackageManager()) != null) startActivity(settings);
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == 88) {
            BatteryMonitor.enable(this, BatteryMonitor.allowed(this));
            showAlertSetting();
        }
    }

    @Override protected void onPause() {
        Prefs.sp(this).unregisterOnSharedPreferenceChangeListener(stateListener);
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        showAlertSetting();
        Prefs.sp(this).registerOnSharedPreferenceChangeListener(stateListener);
        Prefs.requestSync(this);
        refreshStatusText();
        refreshPreview();
    }

    private void refreshPreview() {
        if (currentTab != 1) return;
        try {
            int wDp = mPreviewCompact ? 164 : 252;
            int hDp = 78;
            int wPx = dp(wDp);
            int hPx = dp(hDp);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(wPx, hPx, Gravity.CENTER);
            lp.topMargin = dp(18);
            lp.bottomMargin = dp(18);
            mPreviewHost.setLayoutParams(lp);
            mPreviewHost.removeAllViews();
            RemoteViews rv = BudsClassicWidgetProvider.buildRemoteViews(this, mPreviewCompact);
            View v = rv.apply(this, mPreviewHost);
            disablePreviewClicks(v);
            mPreviewHost.addView(v, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            // Safely apply Xiaomi HyperOS native GPU blur ONLY on our preview view (zero launcher risk)
            SharedPreferences sp = Prefs.sp(this);
            boolean nativeBlur = sp.getBoolean(Prefs.KEY_NATIVE_BLUR_PREVIEW, true);
            int blurR = sp.getInt(Prefs.KEY_NATIVE_BLUR_RADIUS, 90);
            int radiusDp = sp.getInt(Prefs.KEY_RADIUS, 22);
            int smooth = sp.getInt(Prefs.KEY_SMOOTHNESS, 60);
            float cardTop = mPreviewCompact ? dp(5) : 0f;
            float cardBot = mPreviewCompact ? (hPx - dp(5)) : hPx;
            android.graphics.Path clip = CardRenderer.buildSuperellipsePath(
                    0f, cardTop, wPx, cardBot, dp(radiusDp), smooth);
            HyperGlassCompat.Caps caps = HyperGlassCompat.probe(mPreviewHost, getPackageName());
            String res = HyperGlassCompat.applyNativeBlur(mPreviewHost, nativeBlur && caps.miBlur, blurR, clip);
            if (mHyperCapsView != null) {
                mHyperCapsView.setText(!caps.miBlur ? "当前系统未提供原生模糊，已使用模拟效果。" :
                        !nativeBlur ? "原生模糊已关闭" : res.startsWith("ok") ? "原生模糊已开启" : "当前无法启用原生模糊。");
            }
        } catch (Throwable t) {
            if (mHyperCapsView != null) {
                mHyperCapsView.setText("预览异常：" + t.getMessage());
            }
        }
    }

    private void updateSizeChips() {
        boolean config = mAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID;
        String size = mPreviewCompact ? "2×1" : "3×1";
        addWidget.setText(config ? "完成并应用 " + size : "添加 " + size + " 到桌面");
        styleChip(mSizeChip3x1, !mPreviewCompact);
        styleChip(mSizeChip2x1, mPreviewCompact);
    }

    private void updateMaterialChips(int selected) {
        for (int i = 0; i < mMaterialChips.length; i++) {
            styleChip(mMaterialChips[i], i == selected);
        }
    }

    private void updateThemeChips(int selected) {
        for (int i = 0; i < mThemeChips.length; i++) {
            styleChip(mThemeChips[i], i == selected);
        }
    }

    private void styleChip(TextView chip, boolean active) {
        if (chip == null) return;
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(10));
        gd.setColor(active ? 0xFF3576FE : mChipIdleBg);
        chip.setSelected(active);
        chip.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x303f7cff),gd,null));
        chip.setTextColor(active ? 0xFFFFFFFF : mTextMain);
        chip.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    }

    private TextView makeChip(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        return tv;
    }

    private interface BoolCallback {
        void onChanged(boolean checked);
    }

    private Switch makeSwitch(String text, boolean checked, BoolCallback cb) {
        Switch sw = new Switch(this);
        sw.setText(text);
        sw.setMinHeight(dp(48));
        sw.setSwitchPadding(dp(14));
        sw.setTextSize(13.5f);
        sw.setTextColor(mTextMain);
        sw.setPadding(0, dp(10), 0, dp(6));
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, c) -> cb.onChanged(c));
        return sw;
    }

    private void requestPin(boolean compact2x1) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(this);
            if (!mgr.isRequestPinAppWidgetSupported()) {
                Toast.makeText(this, "当前桌面不支持一键添加，请在桌面长按空白处手动添加", Toast.LENGTH_LONG).show();
                return;
            }
            ComponentName cn = new ComponentName(
                    this,
                    compact2x1 ? BudsClassic2x1WidgetProvider.class : BudsClassicWidgetProvider.class
            );
            boolean ok = mgr.requestPinAppWidget(cn, null, null);
            if (!ok) {
                Toast.makeText(this, "请从桌面小组件列表手动添加", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "添加请求失败: " + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshStatusText() {
        device.update();
        SharedPreferences sp = Prefs.sp(this);
        String status = Prefs.status(this);
        if (status != null) {
            if (Prefs.link(this) == LinkState.RETRY) status = "插件未响应，请打开智能穿戴";
            mStatusView.setText(status + BatteryMonitor.history(this)
                    + "\n插件 " + sp.getString(Prefs.KEY_PARAN_VER, "未知")
                    + ("unreachable".equals(sp.getString(Prefs.KEY_LAST_SOURCE, ""))
                    ? " · 请确认 LSPosed 作用域" : ""));
            return;
        }
        String name = Prefs.safeName(sp.getString(Prefs.KEY_DEVICE_NAME, "Galaxy Buds3 Pro"));
        int l = sp.getInt(Prefs.KEY_BAT_L, -1);
        int r = sp.getInt(Prefs.KEY_BAT_R, -1);
        int c = sp.getInt(Prefs.KEY_BAT_CASE, -1);
        boolean cl = sp.getBoolean(Prefs.KEY_CHG_L, false);
        boolean cr = sp.getBoolean(Prefs.KEY_CHG_R, false);
        boolean cc = sp.getBoolean(Prefs.KEY_CHG_CASE, false);
        int noise = sp.getInt(Prefs.KEY_NOISE, 0);
        long ts = sp.getLong(Prefs.KEY_LAST_TS, 0);
        String ver = sp.getString(Prefs.KEY_PARAN_VER, "unknown");
        String timeStr = ts > 0 ? new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(ts)) : "--";

        String message = Prefs.feedback(sp.getString(Prefs.KEY_LAST_SOURCE, ""));
        if (sp.getBoolean(Prefs.KEY_PENDING, false)) message = "等待耳机确认";
        mStatusView.setText(
                "已连接 · " + name + " · " + Prefs.modeLabel(noise)
                        + (message != null ? " · " + message : "") + "\n"
                        + "L " + fmtBat(l, cl) + "  |  R " + fmtBat(r, cr) + "  |  盒 " + fmtBat(c, cc) + "\n"
                        + "插件 " + ver + " · 最后同步 " + timeStr
        );
    }

    private String fmtBat(int v, boolean chg) {
        if (v < 0) return "--";
        return v + "%" + (chg ? " ⚡" : "");
    }

    private LinearLayout makeCard(int bgColor) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(18));
        ll.setBackground(gd);
        int p = dp(16);
        ll.setPadding(p, dp(14), p, dp(14));
        return ll;
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        return lp;
    }

    private TextView makeSectionTitle(String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(color);
        return tv;
    }

    private TextView makeLabel(String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setTextColor(color);
        tv.setPadding(0, dp(10), 0, dp(3));
        return tv;
    }

    private Button makeButton(String text, int bgColor, int textColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(textColor);
        b.setGravity(Gravity.CENTER);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(11));
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x303f7cff),gd,null));
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
