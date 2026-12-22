package com.csm.mushafi.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.csm.mushafi.R;

/** حلقة تقدم ذهبية تتحرك بسلاسة إلى القيمة الجديدة. */
public class RingView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float shown;
    private float target;
    private ValueAnimator animator;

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
        TypedValue accent = new TypedValue();
        c.getTheme().resolveAttribute(R.attr.accent, accent, true);
        arc.setColor(accent.data);
    }

    public void setProgress(float p) {
        target = Math.max(0f, Math.min(1f, p));
        cancelAnimator();
        if (Motion.reduced(getContext()) || Math.abs(target - shown) < 0.01f) {
            setProgressNow(target);
            return;
        }
        ValueAnimator next = ValueAnimator.ofFloat(shown, target);
        animator = next;
        next.setDuration(600);
        next.setInterpolator(new DecelerateInterpolator());
        next.addUpdateListener(v -> {
            shown = (float) v.getAnimatedValue();
            invalidate();
        });
        next.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animator == next) {
                    animator = null;
                }
            }
        });
        next.start();
    }

    private void cancelAnimator() {
        if (animator != null) {
            ValueAnimator old = animator;
            animator = null;
            old.cancel();
        }
    }

    /** تحديث فوري بلا حركة (للعدّاد الحي). */
    public void setProgressNow(float p) {
        cancelAnimator();
        shown = target = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAnimator();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float pad = track.getStrokeWidth();
        box.set(pad, pad, getWidth() - pad, getHeight() - pad);
        canvas.drawOval(box, track);
        canvas.drawArc(box, -90, 360f * shown, false, arc);
    }
}
