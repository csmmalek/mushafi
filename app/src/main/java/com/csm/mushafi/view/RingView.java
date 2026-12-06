package com.csm.mushafi.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** حلقة تقدم ذهبية تتحرك بسلاسة إلى القيمة الجديدة. */
public class RingView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float shown;
    private float target;

    public RingView(Context c) {
        this(c, null);
    }

    public RingView(Context c, AttributeSet a) {
        super(c, a);
        float d = c.getResources().getDisplayMetrics().density;
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(5 * d);
        track.setColor(0x33FFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(5 * d);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(0xFFF0C85A);
    }

    public void setProgress(float p) {
        target = Math.max(0f, Math.min(1f, p));
        ValueAnimator va = ValueAnimator.ofFloat(shown, target);
        va.setDuration(600);
        va.setInterpolator(new DecelerateInterpolator());
        va.addUpdateListener(v -> {
            shown = (float) v.getAnimatedValue();
            invalidate();
        });
        va.start();
    }

    /** تحديث فوري بلا حركة (للعدّاد الحي). */
    public void setProgressNow(float p) {
        shown = target = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float pad = track.getStrokeWidth();
        box.set(pad, pad, getWidth() - pad, getHeight() - pad);
        canvas.drawOval(box, track);
        canvas.drawArc(box, -90, 360f * shown, false, arc);
    }
}
