package com.csm.mushafi.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.animation.LinearInterpolator;

import androidx.appcompat.widget.AppCompatButton;

/** زر ذهبي يمرّ عليه بريق لامع كل بضع ثوانٍ؛ بلا تخصيص أثناء الرسم. */
public class ShimmerButton extends AppCompatButton {
    private static final float RADIUS_DP = 28f;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final RectF rect = new RectF();
    private final Matrix matrix = new Matrix();
    private final LinearGradient band = new LinearGradient(0, 0, 1, 0,
            new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
    private ValueAnimator anim;
    private float phase = 2f;

    public ShimmerButton(Context c) {
        super(c);
        init();
    }

    public ShimmerButton(Context c, AttributeSet a) {
        super(c, a);
        init();
    }

    public ShimmerButton(Context c, AttributeSet a, int s) {
        super(c, a, s);
        init();
    }

    private void init() {
        paint.setShader(band);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (Motion.reduced(getContext()) || anim != null) {
            return;
        }
        anim = ValueAnimator.ofFloat(-0.4f, 1.4f);
        anim.setDuration(1400);
        anim.setInterpolator(new LinearInterpolator());
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setStartDelay(1200);
        anim.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationRepeat(android.animation.Animator a) {
                a.setStartDelay(3200);
            }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (anim != null) {
            anim.cancel();
            anim = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (anim == null || !isEnabled() || phase <= -0.4f || phase >= 1.4f) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        float r = RADIUS_DP * getResources().getDisplayMetrics().density;
        rect.set(0, 0, w, h - 6 * getResources().getDisplayMetrics().density);
        clip.rewind();
        clip.addRoundRect(rect, r, r, Path.Direction.CW);
        int save = c.save();
        c.clipPath(clip);
        float bw = w * 0.35f;
        matrix.setScale(bw, 1f);
        matrix.postTranslate(phase * w - bw / 2f, 0);
        band.setLocalMatrix(matrix);
        c.drawRect(rect, paint);
        c.restoreToCount(save);
    }
}
