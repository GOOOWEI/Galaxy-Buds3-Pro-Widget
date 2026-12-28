package com.goowei.budsclassicwidget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

public final class CardRenderer {
    public static final int STYLE_CLASSIC = 0; // Pure solid 6.1 card
    public static final int STYLE_FROSTED = 1; // Frosted matte glass + crisp rim
    public static final int STYLE_LIQUID = 2;  // Liquid glass sheen + dual specular rim
    public static final int STYLE_CLEAR = 3;   // Ultra-minimal clear glass

    private static final int CORNER_STEPS = 28;

    private CardRenderer() {}

    public static String smoothnessLabel(int smoothnessPct) {
        if (smoothnessPct <= 5) return "标准圆角 (n=2.0)";
        if (smoothnessPct >= 42 && smoothnessPct <= 58) return "小米Logo超椭圆 (n≈3.0)";
        if (smoothnessPct >= 90) return "苹果超椭圆 (n≈4.0)";
        double n = 2.0 + (smoothnessPct / 100.0) * 2.0;
        return String.format(java.util.Locale.US, "连续曲率 (n=%.1f)", n);
    }

    /**
     * Builds a true G2-continuous superellipse (squircle) rounded rectangle Path.
     * - smoothnessPct = 0:   exact circular arc (n = 2.0)
     * - smoothnessPct = 50:  exact Xiaomi 2021 Kenya Hara logo curve (n = 3.0)
     * - smoothnessPct = 100: exact Apple-style squircle curve (n = 4.0)
     * For all n > 2, curvature kappa = 0 at both straight-edge junctions (zero pinch!).
     */
    public static Path buildSuperellipsePath(
            float left, float top, float right, float bottom,
            float radiusPx, int smoothnessPct
    ) {
        Path p = new Path();
        float w = right - left;
        float h = bottom - top;
        if (radiusPx <= 0.5f) {
            p.addRect(left, top, right, bottom, Path.Direction.CW);
            return p;
        }
        float s = Math.max(0f, Math.min(1f, smoothnessPct / 100f));
        // Extend corner box smoothly so visual weight matches circular corner (similar to iOS/MIUIX)
        float extFactor = 1.0f + 0.28f * s;
        float a = Math.min(radiusPx * extFactor, Math.min(w, h) * 0.5f);
        double n = 2.0 + s * 2.0;
        double exp = 2.0 / n;

        // Top-right corner: from (right - a, top) to (right, top + a)
        p.moveTo(left + a, top);
        p.lineTo(right - a, top);
        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = (Math.PI / 2.0) * i / CORNER_STEPS; // 0 -> pi/2
            float dx = (float) (a * Math.pow(Math.sin(t), exp));
            float dy = (float) (a * Math.pow(Math.cos(t), exp));
            p.lineTo((right - a) + dx, (top + a) - dy);
        }

        // Bottom-right corner: from (right, bottom - a) to (right - a, bottom)
        p.lineTo(right, bottom - a);
        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = (Math.PI / 2.0) * i / CORNER_STEPS;
            float dx = (float) (a * Math.pow(Math.cos(t), exp));
            float dy = (float) (a * Math.pow(Math.sin(t), exp));
            p.lineTo((right - a) + dx, (bottom - a) + dy);
        }

        // Bottom-left corner: from (left + a, bottom) to (left, bottom - a)
        p.lineTo(left + a, bottom);
        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = (Math.PI / 2.0) * i / CORNER_STEPS;
            float dx = (float) (a * Math.pow(Math.sin(t), exp));
            float dy = (float) (a * Math.pow(Math.cos(t), exp));
            p.lineTo((left + a) - dx, (bottom - a) + dy);
        }

        // Top-left corner: from (left, top + a) to (left + a, top)
        p.lineTo(left, top + a);
        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = (Math.PI / 2.0) * i / CORNER_STEPS;
            float dx = (float) (a * Math.pow(Math.cos(t), exp));
            float dy = (float) (a * Math.pow(Math.sin(t), exp));
            p.lineTo((left + a) - dx, (top + a) - dy);
        }

        p.close();
        return p;
    }

    // A state change (battery, mode, connection) doesn't change the background.
    // Keep just the most recent bitmap for each size, never a Context or a View.
    private static final Bitmap[] cached = new Bitmap[2];
    private static final String[] keys = new String[2];

    public static synchronized Bitmap renderCard(
            Context ctx,
            boolean compact,
            int style,
            boolean dark,
            int opacityPct,
            int radiusDp,
            int smoothnessPct
    ) {
        float density = ctx.getResources().getDisplayMetrics().density;
        float wDp = compact ? 164f : 252f;
        float hDp = compact ? 68f : 78f;
        float scale = Math.min(3f, Math.max(2f, density));
        int slot = compact ? 1 : 0;
        String key = scale + "/" + style + "/" + dark + "/" + opacityPct + "/" + radiusDp + "/" + smoothnessPct;
        if (key.equals(keys[slot]) && !cached[slot].isRecycled()) return cached[slot];
        Bitmap result = drawCard(wDp, hDp, scale, style, dark, opacityPct, radiusDp, smoothnessPct);
        cached[slot] = result;
        keys[slot] = key;
        return result;
    }

    private static Bitmap drawCard(float wDp, float hDp, float scale, int style,
                                   boolean dark, int opacityPct, int radiusDp, int smoothnessPct) {
        int w = Math.max(1, Math.round(wDp * scale));
        int h = Math.max(1, Math.round(hDp * scale));

        int clampedOp = Math.max(0, Math.min(100, opacityPct));
        float rPx = Math.max(0, radiusDp) * scale;

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        float strokeW = (style == STYLE_CLASSIC) ? 0f : (style == STYLE_LIQUID ? 1.15f * scale : 0.85f * scale);
        float inset = strokeW * 0.5f + 0.75f;
        Path path = buildSuperellipsePath(inset, inset, w - inset, h - inset, rPx, smoothnessPct);

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        int baseRgb = dark ? 0x1E1E22 : 0xFAFAFC;
        int alpha = Math.round(clampedOp * 255f / 100f);

        if (style == STYLE_CLASSIC) {
            fill.setColor(withAlpha(baseRgb, alpha));
            c.drawPath(path, fill);
            return bmp;
        }

        if (style == STYLE_FROSTED) {
            int topColor = dark
                    ? withAlpha(0x2C2C32, Math.min(255, alpha + 18))
                    : withAlpha(0xFFFFFF, Math.min(255, alpha + 16));
            int botColor = dark
                    ? withAlpha(0x18181C, alpha)
                    : withAlpha(0xF0F0F5, alpha);
            fill.setShader(new LinearGradient(0, 0, 0, h, topColor, botColor, Shader.TileMode.CLAMP));
            c.drawPath(path, fill);

            Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(strokeW);
            int rimTop = dark ? 0x56FFFFFF : 0xDCFFFFFF;
            int rimBot = dark ? 0x18FFFFFF : 0x48FFFFFF;
            rim.setShader(new LinearGradient(0, 0, 0, h, rimTop, rimBot, Shader.TileMode.CLAMP));
            c.drawPath(path, rim);
            return bmp;
        }

        if (style == STYLE_LIQUID) {
            int c1 = dark
                    ? withAlpha(0x3A3A44, Math.min(255, alpha + 26))
                    : withAlpha(0xFFFFFF, Math.min(255, alpha + 26));
            int c2 = dark
                    ? withAlpha(0x1C1C22, Math.max(0, alpha - 14))
                    : withAlpha(0xEAEAF2, Math.max(0, alpha - 18));
            int c3 = dark
                    ? withAlpha(0x2F303A, Math.min(255, alpha + 12))
                    : withAlpha(0xF8F9FF, Math.min(255, alpha + 12));
            fill.setShader(new LinearGradient(
                    0, 0, w, h,
                    new int[]{c1, c2, c3},
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP
            ));
            c.drawPath(path, fill);

            // Soft top specular sheen band
            Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
            int shTop = dark ? withAlpha(0xFFFFFF, 34) : withAlpha(0xFFFFFF, Math.min(130, alpha / 2 + 40));
            sheen.setShader(new LinearGradient(0, inset, 0, h * 0.48f, shTop, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawPath(path, sheen);

            // Dual-corner liquid glass specular rim
            Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(strokeW);
            int r1 = dark ? 0x99FFFFFF : 0xF5FFFFFF;
            int r2 = dark ? 0x16FFFFFF : 0x35FFFFFF;
            int r3 = dark ? 0x55CFE2FF : 0x90FFFFFF;
            rim.setShader(new LinearGradient(
                    0, 0, w, h,
                    new int[]{r1, r2, r3},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP
            ));
            c.drawPath(path, rim);
            return bmp;
        }

        // STYLE_CLEAR
        int clearAlpha = Math.round(alpha * 0.35f);
        fill.setColor(withAlpha(dark ? 0x000000 : 0xFFFFFF, clearAlpha));
        c.drawPath(path, fill);

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(strokeW);
        rim.setColor(dark ? 0x3DFFFFFF : 0x80FFFFFF);
        c.drawPath(path, rim);
        return bmp;
    }

    private static int withAlpha(int rgb, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(rgb), Color.green(rgb), Color.blue(rgb));
    }
}
