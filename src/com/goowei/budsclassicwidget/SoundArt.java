package com.goowei.budsclassicwidget;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Static sound contours for the device and wallpaper previews. */
final class SoundArt extends View {
    private final boolean dark, wallpaper;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private Shader background, shadow;

    SoundArt(Context context, boolean dark, boolean wallpaper) {
        super(context);
        this.dark = dark;
        this.wallpaper = wallpaper;
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w == 0 || h == 0) return;
        int[] colors = wallpaper ? new int[]{0xff253a96,0xff5281ee,0xff87cafa}
                : dark ? new int[]{0xff203454,0xff19243a,0xff171e2b}
                : new int[]{0xffe0ebff,0xffecf4ff,0xffffffff};
        background = new LinearGradient(0, 0, wallpaper ? w : 0, h, colors, null, Shader.TileMode.CLAMP);
        shadow = new RadialGradient(0,0,1,dark ? 0x77000000 : 0x44375680,0x00375680,Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth(), h=getHeight();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(background);
        canvas.drawRect(0,0,w,h,paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(getResources().getDisplayMetrics().density * .65f);
        paint.setColor(wallpaper ? 0x50ffffff : dark ? 0x3273acff : 0x454d8bf8);
        for (int i=0;i<18;i++) {
            float k=i/17f;
            line.reset();
            line.moveTo(-.05f*w,(.25f+k*.42f)*h);
            line.cubicTo(.27f*w,(.23f+1.12f*k)*h, .38f*w,(1.15f-.63f*k)*h,.55f*w,(.61f-.32f*k)*h);
            line.cubicTo(.76f*w,(-.04f+.26f*k)*h,.8f*w,(.35f+.57f*k)*h,1.06f*w,(.36f+.24f*k)*h);
            canvas.drawPath(line,paint);
        }
        if (!wallpaper) {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(shadow);
            canvas.save();
            canvas.translate(w/2,h*.88f);
            canvas.scale(w*.25f,h*.06f);
            canvas.drawCircle(0,0,1,paint);
            canvas.restore();
        }
    }
}
