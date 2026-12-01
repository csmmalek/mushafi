package com.csm.mushafi.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import com.csm.mushafi.R;

/** بوصلة: القرص يدور عكس اتجاه الجهاز، وعلامة ذهبية على زاوية القبلة. */
public class QiblaView extends View {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path arrow = new android.graphics.Path();
    private float heading;
    private float qibla;
    private boolean aligned;
    private int accent;
    private int primary;
    private int muted;
    private static final String[] CARD = {"ش", "ق", "ج", "غ"};

    public QiblaView(Context c, AttributeSet a) {
        super(c, a);
        accent = attr(R.attr.accent);
        primary = attr(R.attr.textPrimary);
        muted = attr(R.attr.textMuted);
        float d = getResources().getDisplayMetrics().density;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(2 * d);
        tick.setStrokeWidth(1.5f * d);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(18 * d);
        text.setFakeBoldText(true);
        mark.setStyle(Paint.Style.FILL);
    }

    private int attr(int a) {
        TypedValue tv = new TypedValue();
        getContext().getTheme().resolveAttribute(a, tv, true);
        return tv.data;
    }

    public void set(float headingDeg, float qiblaDeg, boolean isAligned) {
        heading = headingDeg;
        qibla = qiblaDeg;
        aligned = isAligned;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(cx, cy) - 16 * d;
        glow.setColor(aligned ? 0x55F5C65A : 0x1AF5C65A);
        c.drawCircle(cx, cy, r + 10 * d, glow);
        ring.setColor(accent);
        c.drawCircle(cx, cy, r, ring);
        c.save();
        c.rotate(-heading, cx, cy);
        for (int a = 0; a < 360; a += 10) {
            boolean major = a % 90 == 0;
            tick.setColor(major ? accent : muted);
            float len = major ? 14 * d : 7 * d;
            c.save();
            c.rotate(a, cx, cy);
            c.drawLine(cx, cy - r, cx, cy - r + len, tick);
            c.restore();
        }
        text.setColor(primary);
        for (int i = 0; i < 4; i++) {
            c.save();
            c.rotate(i * 90, cx, cy);
            c.save();
            c.translate(cx, cy - r + 40 * d);
            c.rotate(-(i * 90) + heading);
            c.drawText(CARD[i], 0, 6 * d, text);
            c.restore();
            c.restore();
        }
        // علامة القبلة على الحلقة
        c.save();
        c.rotate(qibla, cx, cy);
        mark.setColor(accent);
        arrow.rewind();
        arrow.moveTo(cx, cy - r - 8 * d);
        arrow.lineTo(cx - 14 * d, cy - r + 26 * d);
        arrow.lineTo(cx + 14 * d, cy - r + 26 * d);
        arrow.close();
        c.drawPath(arrow, mark);
        tick.setColor(accent);
        tick.setStrokeWidth(3 * d);
        c.drawLine(cx, cy - r + 26 * d, cx, cy - 20 * d, tick);
        tick.setStrokeWidth(1.5f * d);
        c.restore();
        c.restore();
        // مؤشر ثابت أعلى الشاشة (اتجاه الهاتف)
        mark.setColor(primary);
        arrow.rewind();
        arrow.moveTo(cx, cy - r - 18 * d);
        arrow.lineTo(cx - 8 * d, cy - r - 2 * d);
        arrow.lineTo(cx + 8 * d, cy - r - 2 * d);
        arrow.close();
        c.drawPath(arrow, mark);
        mark.setColor(accent);
        c.drawCircle(cx, cy, 6 * d, mark);
    }
}
