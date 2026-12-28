package com.goowei.budsclassicwidget;

import android.graphics.Path;
import android.view.View;

import java.lang.reflect.Method;

/**
 * Safe reflection wrapper for Xiaomi HyperOS native View blur / material APIs.
 * Verified on Xiaomi 17 Pro Max (HyperOS OS4.0 / Android 17 framework.jar classes4.dex).
 * All calls are guarded with try/catch so missing/changed APIs degrade gracefully.
 */
public final class HyperGlassCompat {
    private HyperGlassCompat() {}

    public static final class Caps {
        public final boolean miBlur;
        public final boolean bionicMaterial;
        public final boolean smoothCorner;
        public final int materialTypesMask;

        Caps(boolean miBlur, boolean bionicMaterial, boolean smoothCorner, int materialTypesMask) {
            this.miBlur = miBlur;
            this.bionicMaterial = bionicMaterial;
            this.smoothCorner = smoothCorner;
            this.materialTypesMask = materialTypesMask;
        }

        public String summary() {
            return "MiBlur=" + miBlur
                    + " · BionicGlass=" + bionicMaterial
                    + " · SmoothCorner=" + smoothCorner
                    + " · Types=0x" + Integer.toHexString(materialTypesMask);
        }
    }

    public static Caps probe(View v, String pkgName) {
        boolean miBlur = callStaticBool("android.view.ViewRootImpl", "getSupportedMiBlur", false);
        boolean bionic = callStaticBool("android.view.ViewRootImpl", "getSupportedBionicMaterial", false);
        boolean smooth = false;
        int types = 0;
        if (v != null) {
            try {
                Method m = View.class.getDeclaredMethod("smoothCornerEnabled");
                m.setAccessible(true);
                Object r = m.invoke(v);
                if (r instanceof Boolean) smooth = (Boolean) r;
            } catch (Throwable ignored) {}
            try {
                Method m = View.class.getDeclaredMethod("getMiSupportedMaterialTypes", String.class);
                m.setAccessible(true);
                Object r = m.invoke(v, pkgName);
                if (r instanceof Integer) types = (Integer) r;
            } catch (Throwable ignored) {}
        }
        return new Caps(miBlur, bionic, smooth, types);
    }

    /**
     * Applies Xiaomi native hardware background blur clipped to a superellipse Path.
     * Returns a short status string describing what succeeded (for diagnostics).
     */
    public static String applyNativeBlur(View target, boolean enable, int radiusPx, Path clipPath) {
        if (target == null) return "no_target";
        try {
            if (!enable) {
                invokeVoid(target, "setMiBackgroundBlurMode", new Class[]{int.class}, new Object[]{0});
                invokeVoid(target, "setMiBackgroundBlurRadius", new Class[]{int.class}, new Object[]{0});
                return "disabled";
            }
            int clamped = Math.max(0, Math.min(400, radiusPx));
            invokeVoid(target, "setSmoothCornerEnabled", new Class[]{boolean.class}, new Object[]{true});
            invokeVoid(target, "setMiBackgroundBlurMode", new Class[]{int.class}, new Object[]{1});
            invokeVoid(target, "setMiBackgroundBlurRadius", new Class[]{int.class}, new Object[]{clamped});
            if (clipPath != null) {
                invokeVoid(target, "setMiBackgroundBlurPath", new Class[]{Path.class}, new Object[]{clipPath});
            }
            target.invalidate();
            return "ok(mode=1,r=" + clamped + "px)";
        } catch (Throwable t) {
            return "err:" + t.getClass().getSimpleName() + ":" + t.getMessage();
        }
    }

    private static void invokeVoid(Object obj, String name, Class<?>[] types, Object[] args) throws Exception {
        Method m = obj.getClass().getMethod(name, types);
        m.invoke(obj, args);
    }

    private static boolean callStaticBool(String clsName, String methodName, boolean def) {
        try {
            Class<?> cls = Class.forName(clsName);
            Method m = cls.getDeclaredMethod(methodName);
            m.setAccessible(true);
            Object r = m.invoke(null);
            return (r instanceof Boolean) ? (Boolean) r : def;
        } catch (Throwable t) {
            return def;
        }
    }
}
