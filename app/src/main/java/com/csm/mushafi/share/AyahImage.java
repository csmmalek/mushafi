package com.csm.mushafi.share;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.core.content.res.ResourcesCompat;

import com.csm.mushafi.R;

import java.io.File;
import java.io.FileOutputStream;

/** يرسم آية بتصميم رمضاني (أزرق وذهبي) كصورة PNG للمشاركة. النص يُمرَّر كما هو دون أي تعديل. */
public final class AyahImage {
    public static final int W = 1080;
    public static final int H = 1350;

    private AyahImage() {
    }

    public static Bitmap render(Context c, String ayahText, String caption) {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, 0, H, 0xFF0B1B4A, 0xFF16307A, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, W, H, bg);

        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        glow.setShader(new RadialGradient(W / 2f, 260, 520, 0x55D4A63A, 0x00D4A63A, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, W, H, glow);

        Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
        gold.setColor(0xFFD4A63A);
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(6);
        cv.drawRoundRect(40, 40, W - 40, H - 40, 36, 36, gold);
        gold.setStrokeWidth(2);
        cv.drawRoundRect(62, 62, W - 62, H - 62, 26, 26, gold);

        drawCrescent(cv, W / 2f, 170, 62);
        drawStar(cv, W / 2f + 108, 150, 22);

        Typeface quran = ResourcesCompat.getFont(c, R.font.hafs_uthmanic);
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xFFFFF6DD);
        if (quran != null) {
            tp.setTypeface(quran);
        }
        int width = W - 220;
        StaticLayout layout = null;
        // نصغّر الخط حتى يتسع النص في المساحة المتاحة
        for (float size = 78; size >= 34; size -= 4) {
            tp.setTextSize(size);
            layout = StaticLayout.Builder.obtain(ayahText, 0, ayahText.length(), tp, width)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0, 1.45f)
                    .build();
            if (layout.getHeight() <= 760) {
                break;
            }
        }
        cv.save();
        cv.translate(110, 300 + (760 - layout.getHeight()) / 2f);
        layout.draw(cv);
        cv.restore();

        TextPaint cap = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        cap.setColor(0xFFD4A63A);
        cap.setTextSize(44);
        cap.setTextAlign(Paint.Align.CENTER);
        cv.drawText(caption, W / 2f, 1130, cap);

        TextPaint brand = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        brand.setColor(0xAAFFF6DD);
        brand.setTextSize(34);
        brand.setTextAlign(Paint.Align.CENTER);
        cv.drawText(c.getString(R.string.app_name), W / 2f, 1230, brand);
        return bmp;
    }

    private static void drawCrescent(Canvas cv, float cx, float cy, float r) {
        Path outer = new Path();
        outer.addCircle(cx, cy, r, Path.Direction.CW);
        Path inner = new Path();
        inner.addCircle(cx + r * 0.42f, cy - r * 0.08f, r * 0.84f, Path.Direction.CW);
        outer.op(inner, Path.Op.DIFFERENCE);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFD4A63A);
        cv.drawPath(outer, p);
    }

    private static void drawStar(Canvas cv, float cx, float cy, float r) {
        Path star = new Path();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r : r * 0.42f;
            float x = cx + (float) Math.cos(a) * rr;
            float y = cy + (float) Math.sin(a) * rr;
            if (i == 0) {
                star.moveTo(x, y);
            } else {
                star.lineTo(x, y);
            }
        }
        star.close();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFD4A63A);
        cv.drawPath(star, p);
    }

    /** يحفظ الصورة في ذاكرة التطبيق المؤقتة ويرجع الملف. */
    public static File save(Context c, Bitmap bmp) throws Exception {
        File dir = new File(c.getCacheDir(), "shared");
        dir.mkdirs();
        File f = new File(dir, "ayah.png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return f;
    }
}
