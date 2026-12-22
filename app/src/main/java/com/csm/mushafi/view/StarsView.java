package com.csm.mushafi.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/** نجوم خفيفة تتلألأ في أعلى الشاشة (زينة فقط، تتوقف عند إخفاء الشاشة). */
public class StarsView extends View {

    private static final int N = 36;
    private final float[] x = new float[N];
    private final float[] y = new float[N];
    private final float[] r = new float[N];
    private final float[] phase = new float[N];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean running;

    public StarsView(Context c) {
        this(c, null);
    }

    public StarsView(Context c, AttributeSet a) {
        super(c, a);
        Random rnd = new Random(7);
        float d = c.getResources().getDisplayMetrics().density;
        for (int i = 0; i < N; i++) {
            x[i] = rnd.nextFloat();
            y[i] = rnd.nextFloat();
            r[i] = (0.8f + rnd.nextFloat() * 1.6f) * d;
            phase[i] = rnd.nextFloat() * 6.28f;
        }
        paint.setColor(0xFFFFF1C2);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateRunning();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateRunning();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateRunning();
    }

    private void updateRunning() {
        boolean shouldRun = isAttachedToWindow() && isShown()
                && getWindowVisibility() == VISIBLE && !Motion.reduced(getContext());
        if (running != shouldRun) {
            running = shouldRun;
            if (running) {
                postInvalidate();
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        double t = running ? System.currentTimeMillis() / 1000.0 : 0;
        for (int i = 0; i < N; i++) {
            float a = (float) (0.5 + 0.5 * Math.sin(t * 1.3 + phase[i]));
            paint.setAlpha((int) (40 + 150 * a));
            canvas.drawCircle(x[i] * getWidth(), y[i] * getHeight(), r[i] * (0.7f + 0.5f * a), paint);
        }
        if (running) {
            postInvalidateDelayed(100);
        }
    }
}
