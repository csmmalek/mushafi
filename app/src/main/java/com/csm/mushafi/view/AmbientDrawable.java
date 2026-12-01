package com.csm.mushafi.view;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;

/** خلفية التطبيق مع توهّجين محيطيين يطفوان ببطء؛ تتوقف الحركة عند الإيقاف المؤقت. */
public final class AmbientDrawable extends Drawable {
    private final Drawable base;
    private final int colorA;
    private final int colorB;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient unitA;
    private final RadialGradient unitB;
    private final android.graphics.Matrix m = new android.graphics.Matrix();
    private ValueAnimator anim;
    private float t;

    public AmbientDrawable(Drawable base, int colorA, int colorB) {
        this.base = base;
        this.colorA = colorA;
        this.colorB = colorB;
        unitA = new RadialGradient(0, 0, 1f, colorA, 0x00000000, Shader.TileMode.CLAMP);
        unitB = new RadialGradient(0, 0, 1f, colorB, 0x00000000, Shader.TileMode.CLAMP);
    }

    public void start() {
        if (anim != null) {
            return;
        }
        anim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        anim.setDuration(40_000);
        anim.setInterpolator(new LinearInterpolator());
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.addUpdateListener(a -> {
            t = (float) a.getAnimatedValue();
            invalidateSelf();
        });
        anim.start();
    }

    public void stop() {
        if (anim != null) {
            anim.cancel();
            anim = null;
        }
    }

    @Override
    protected void onBoundsChange(android.graphics.Rect b) {
        base.setBounds(b);
    }

    @Override
    public void draw(@NonNull Canvas c) {
        base.draw(c);
        int w = getBounds().width();
        int h = getBounds().height();
        if (w == 0 || h == 0) {
            return;
        }
        float r = Math.max(w, h) * 0.55f;
        glow(c, unitA, w * (0.80f + 0.12f * (float) Math.sin(t)), h * (0.12f + 0.06f * (float) Math.cos(t)), r);
        glow(c, unitB, w * (0.15f + 0.10f * (float) Math.cos(t * 1.0f)), h * (0.90f - 0.06f * (float) Math.sin(t)), r * 1.1f);
    }

    private void glow(Canvas c, RadialGradient unit, float x, float y, float r) {
        m.setScale(r, r);
        m.postTranslate(x, y);
        unit.setLocalMatrix(m);
        paint.setShader(unit);
        c.drawCircle(x, y, r, paint);
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        paint.setColorFilter(cf);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
