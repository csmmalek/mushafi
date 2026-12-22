package com.csm.mushafi.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * تقليب صفحة بطيّ قطري يتبع الإصبع: تُمسك زاوية الصفحة أو حافتها، فينطوي الجزء الذي يلي الزاوية
 * على خطّ الطيّ (العمود المنصّف بين الزاوية والإصبع) ويظهر ظهر الورقة فوق الصفحة، مع ظلال وانحناء
 * مُحاكى عند الطيّ وسُمك للحافة. تُرسم الصفحتان من صورتين ثابتتين (لا إعادة تخطيط أثناء الحركة).
 *
 * <p>الحالة هي موضع الإصبع F (الزاوية المسحوبة). F = الزاوية A تعني صفحة مستوية، و F بعيدة جهة
 * اليمين تعني أن الصفحة انصرفت بالكامل.
 */
public final class PageCurlView extends View {

    public interface Done {
        void onFinished(boolean completed);
    }

    private Bitmap top;
    private Bitmap under;
    private int paper = Color.parseColor("#F6EBCF");
    private boolean forward = true;
    private float ax;
    private float ay;
    private float fx;
    private float fy;
    private ValueAnimator animator;

    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint ghostPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix mirror = new Matrix();
    private final Matrix gm = new Matrix();
    private final float[] values = new float[9];

    public PageCurlView(Context context, AttributeSet attrs) {
        super(context, attrs);
        ghostPaint.setAlpha(30);
        line.setStyle(Paint.Style.STROKE);
        fill.setStyle(Paint.Style.FILL);
    }

    /** يبدأ تقليباً: topPage تنطوي و underPage تنكشف. bottomCorner: تُمسك الزاوية السفلية. */
    public void begin(Bitmap topPage, Bitmap underPage, int paperColor, boolean forwardTurn,
                      boolean bottomCorner) {
        cancelAnimation();
        top = topPage;
        under = underPage;
        paper = paperColor;
        forward = forwardTurn;
        ax = 0f;
        ay = bottomCorner ? topPage.getHeight() : 0f;
        if (forward) {
            fx = ax;
            fy = ay;
        } else {
            fx = 2.3f * topPage.getWidth();
            fy = ay;
        }
        setVisibility(VISIBLE);
        invalidate();
    }

    public void end() {
        cancelAnimation();
        setVisibility(GONE);
        top = null;
        under = null;
    }

    private int pw() {
        return top != null ? top.getWidth() : getWidth();
    }

    private int ph() {
        return top != null ? top.getHeight() : getHeight();
    }

    public boolean isBusy() {
        return animator != null && animator.isRunning();
    }

    /** الزاوية تتبع الإصبع: dx إزاحته الأفقية عن نقطة اللمس، dy إزاحته الرأسية. */
    public void dragForward(float dx, float dy) {
        fx = clamp(ax + Math.max(0f, dx), 0f, 2.3f * pw());
        fy = clamp(ay + dy * 0.9f, 0f, ph());
        invalidate();
    }

    /** للخلف: خطّ الطيّ يتبع الإصبع؛ left = مسافة سحب الإصبع نحو اليسار من الحافة اليمنى. */
    public void dragBackward(float left, float dy) {
        fx = clamp(2.3f * pw() - 2f * Math.max(0f, left) , 0f, 2.3f * pw());
        fy = clamp(ay + dy * 0.5f, 0f, ph());
        invalidate();
    }

    /** نسبة امتداد الطيّ: موضع خطّ الطيّ الأفقي ÷ العرض (0 مستوية، 1 انصرفت). */
    public float progress() {
        return clamp(((ax + fx) / 2f) / Math.max(1f, pw()), 0f, 1f);
    }

    /** يُكمل الحركة بعد رفع الإصبع إلى الإتمام أو العودة، بسرعة تناسب المسافة المتبقية. */
    public void finish(boolean complete, Done done) {
        cancelAnimation();
        final float tx;
        final float ty = ay;
        // الإتمام: للأمام تنصرف الصفحة (F بعيدة)، وللخلف تستقرّ (F = الزاوية)
        if (complete == forward) {
            tx = 2.3f * pw();
        } else {
            tx = ax;
        }
        if (Motion.reduced(getContext())) {
            fx = tx;
            fy = ay;
            invalidate();
            if (done != null) {
                done.onFinished(complete);
            }
            return;
        }
        final float sx = fx;
        final float sy = fy;
        animator = ValueAnimator.ofFloat(0f, 1f);
        float dist = Math.abs(tx - sx) / (2.3f * Math.max(1, pw()));
        animator.setDuration((long) (140 + 380 * dist));
        animator.setInterpolator(new DecelerateInterpolator(1.4f));
        animator.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            fx = sx + (tx - sx) * t;
            fy = sy + (ty - sy) * t;
            invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean canceled;

            @Override
            public void onAnimationCancel(Animator animation) {
                canceled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!canceled && done != null) {
                    done.onFinished(complete);
                }
            }
        });
        animator.start();
    }

    private void cancelAnimation() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** يقصّ مضلّعاً (xy متتالية) بنصف مستوى ويكتب الناتج في out؛ يعيد عدد النقاط. */
    private static int clipPoly(float[] poly, int n, float[] out, float mx, float my, float nx, float ny, int sign) {
        int count = 0;
        for (int i = 0; i < n; i++) {
            float x1 = poly[2 * i];
            float y1 = poly[2 * i + 1];
            float x2 = poly[2 * ((i + 1) % n)];
            float y2 = poly[2 * ((i + 1) % n) + 1];
            float s1 = ((x1 - mx) * nx + (y1 - my) * ny) * sign;
            float s2 = ((x2 - mx) * nx + (y2 - my) * ny) * sign;
            if (s1 >= 0) {
                out[2 * count] = x1;
                out[2 * count + 1] = y1;
                count++;
            }
            if ((s1 >= 0) != (s2 >= 0)) {
                float t = s1 / (s1 - s2);
                out[2 * count] = x1 + (x2 - x1) * t;
                out[2 * count + 1] = y1 + (y2 - y1) * t;
                count++;
            }
        }
        return count;
    }

    private static void fillPath(Path path, float[] p, int n) {
        path.reset();
        for (int i = 0; i < n; i++) {
            if (i == 0) {
                path.moveTo(p[0], p[1]);
            } else {
                path.lineTo(p[2 * i], p[2 * i + 1]);
            }
        }
        path.close();
    }

    /** يضبط تدرّجاً وحدوياً (0→1 على المحور السيني) ليبدأ من (mx,my) ويمتد بالمتجه (vx,vy). */
    private void aim(LinearGradient g, float mx, float my, float vx, float vy) {
        values[Matrix.MSCALE_X] = vx;
        values[Matrix.MSKEW_X] = -vy;
        values[Matrix.MTRANS_X] = mx;
        values[Matrix.MSKEW_Y] = vy;
        values[Matrix.MSCALE_Y] = vx;
        values[Matrix.MTRANS_Y] = my;
        values[Matrix.MPERSP_0] = 0f;
        values[Matrix.MPERSP_1] = 0f;
        values[Matrix.MPERSP_2] = 1f;
        gm.setValues(values);
        g.setLocalMatrix(gm);
    }

    private static LinearGradient unit(int[] colors, float[] stops) {
        return new LinearGradient(0f, 0f, 1f, 0f, colors, stops, Shader.TileMode.CLAMP);
    }

    // كائنات الرسم تُنشأ مرة واحدة (لا تخصيص أثناء الإطار حتى لا يتقطّع التقليب)
    private final float[] rectBuf = new float[8];
    private final float[] keptBuf = new float[24];
    private final float[] cornerBuf = new float[24];
    private final float[] flapBuf = new float[24];
    private final float[] pt = new float[2];
    private final Path keptPath = new Path();
    private final Path cornerPath = new Path();
    private final Path flapPath = new Path();
    private final LinearGradient gUnder = unit(
            new int[]{Color.argb(110, 0, 0, 0), Color.TRANSPARENT}, null);
    private final LinearGradient gKept = unit(
            new int[]{Color.argb(95, 0, 0, 0), Color.TRANSPARENT}, null);
    private final LinearGradient gFlap = unit(
            new int[]{Color.argb(150, 0, 0, 0), Color.argb(0, 0, 0, 0),
                    Color.argb(60, 255, 255, 255), Color.argb(0, 255, 255, 255)},
            new float[]{0f, 0.45f, 0.62f, 1f});

    @Override
    protected void onDraw(Canvas canvas) {
        if (top == null || under == null) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        float dxv = fx - ax;
        float dyv = fy - ay;
        float dist = (float) Math.hypot(dxv, dyv);
        canvas.drawBitmap(under, 0, 0, bitmapPaint);
        if (dist < 1.5f) {
            canvas.drawBitmap(top, 0, 0, bitmapPaint);
            return;
        }
        float nx = dxv / dist;
        float ny = dyv / dist;
        float mx = (ax + fx) / 2f;
        float my = (ay + fy) / 2f;
        rectBuf[0] = 0;
        rectBuf[1] = 0;
        rectBuf[2] = w;
        rectBuf[3] = 0;
        rectBuf[4] = w;
        rectBuf[5] = h;
        rectBuf[6] = 0;
        rectBuf[7] = h;
        int keptN = clipPoly(rectBuf, 4, keptBuf, mx, my, nx, ny, 1);
        int cornerN = clipPoly(rectBuf, 4, cornerBuf, mx, my, nx, ny, -1);
        if (keptN < 3) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float soft = Math.max(26f * density, w * 0.07f);
        fillPath(keptPath, keptBuf, keptN);

        // ظلّ خطّ الطيّ على الصفحة التي تحتها (جهة الزاوية)
        if (cornerN >= 3) {
            fillPath(cornerPath, cornerBuf, cornerN);
            canvas.save();
            canvas.clipPath(cornerPath);
            aim(gUnder, mx, my, -nx * soft * 1.4f, -ny * soft * 1.4f);
            shade.setShader(gUnder);
            canvas.drawPaint(shade);
            shade.setShader(null);
            canvas.restore();
        }

        // الجزء المثبّت من الصفحة العليا
        canvas.save();
        canvas.clipPath(keptPath);
        canvas.drawBitmap(top, 0, 0, bitmapPaint);
        // ظلّ الجزء المنقلب على الجزء المثبّت قرب الطيّ
        aim(gKept, mx, my, nx * soft * 1.2f, ny * soft * 1.2f);
        shade.setShader(gKept);
        canvas.drawPaint(shade);
        shade.setShader(null);

        // الجزء المنقلب (ظهر الورقة): انعكاس منطقة الزاوية حول خطّ الطيّ
        if (cornerN >= 3) {
            float c2 = 2f * (nx * mx + ny * my);
            values[Matrix.MSCALE_X] = 1f - 2f * nx * nx;
            values[Matrix.MSKEW_X] = -2f * nx * ny;
            values[Matrix.MTRANS_X] = c2 * nx;
            values[Matrix.MSKEW_Y] = -2f * nx * ny;
            values[Matrix.MSCALE_Y] = 1f - 2f * ny * ny;
            values[Matrix.MTRANS_Y] = c2 * ny;
            values[Matrix.MPERSP_0] = 0f;
            values[Matrix.MPERSP_1] = 0f;
            values[Matrix.MPERSP_2] = 1f;
            mirror.setValues(values);

            for (int i = 0; i < cornerN; i++) {
                pt[0] = cornerBuf[2 * i];
                pt[1] = cornerBuf[2 * i + 1];
                mirror.mapPoints(pt);
                flapBuf[2 * i] = pt[0];
                flapBuf[2 * i + 1] = pt[1];
            }
            fillPath(flapPath, flapBuf, cornerN);
            line.setColor(Color.argb(26, 0, 0, 0));
            for (int k = 3; k >= 1; k--) {
                line.setStrokeWidth(k * 5f * density);
                canvas.drawPath(flapPath, line);
            }

            canvas.save();
            canvas.concat(mirror);
            canvas.clipPath(cornerPath);
            fill.setColor(paper);
            canvas.drawPaint(fill);
            canvas.drawBitmap(top, 0, 0, ghostPaint);
            // انحناء الورقة عند الطيّ: ظلّ عميق عند الخط ثم لمعة ثم رجوع للون الورق
            aim(gFlap, mx, my, -nx * soft, -ny * soft);
            shade.setShader(gFlap);
            canvas.drawPaint(shade);
            shade.setShader(null);
            canvas.restore();

            // سُمك حافة الورقة المنقلبة
            line.setStrokeWidth(1.6f * density);
            line.setColor(Color.argb(150, 255, 255, 255));
            canvas.drawPath(flapPath, line);
            line.setStrokeWidth(0.8f * density);
            line.setColor(Color.argb(120, 0, 0, 0));
            canvas.drawPath(flapPath, line);
        }
        canvas.restore();
    }
}
