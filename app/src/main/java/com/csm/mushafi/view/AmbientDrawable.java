package com.csm.mushafi.view;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;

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
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running;
    private float t;
    private final Runnable frame = new Runnable() {
        @Override
        public void run() {
            if (!running) {
                return;
            }
            t += 0.01f;
            invalidateSelf();
            handler.postDelayed(this, 100);
        }
    };

    private float[] starX;
    private float[] starY;
    private float[] starR;
    private int[] starK;
    private int starColor;
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** نجوم تتلألأ ببطء (حلقة متكاملة مع دورة الحركة). */
    public AmbientDrawable withStars(int color, float density) {
        java.util.Random r = new java.util.Random(7);
        int n = 34;
        starX = new float[n];
        starY = new float[n];
        starR = new float[n];
        starK = new int[n];
        for (int i = 0; i < n; i++) {
            starX[i] = r.nextFloat();
            starY[i] = r.nextFloat() * 0.85f;
            starR[i] = (0.6f + r.nextFloat() * 1.4f) * density;
            starK[i] = 2 + r.nextInt(5);
        }
        starColor = color;
        return this;
    }

    public AmbientDrawable(Drawable base, int colorA, int colorB) {
        this.base = base;
        this.colorA = colorA;
        this.colorB = colorB;
        unitA = new RadialGradient(0, 0, 1f, colorA, 0x00000000, Shader.TileMode.CLAMP);
        unitB = new RadialGradient(0, 0, 1f, colorB, 0x00000000, Shader.TileMode.CLAMP);
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        handler.removeCallbacks(frame);
        handler.post(frame);
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(frame);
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
        if (starX != null) {
            starPaint.setColor(starColor);
            int a0 = android.graphics.Color.alpha(starColor);
            for (int i = 0; i < starX.length; i++) {
                float tw = 0.5f + 0.5f * (float) Math.sin(t * starK[i] + i);
                starPaint.setAlpha((int) (a0 * (0.25f + 0.75f * tw)));
                c.drawCircle(starX[i] * w, starY[i] * h, starR[i] * (0.8f + 0.4f * tw), starPaint);
            }
        }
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
