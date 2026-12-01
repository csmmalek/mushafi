package com.csm.mushafi;

import android.content.Context;

import com.csm.mushafi.mushaf.MushafMeta;
import com.csm.mushafi.plan.RamadanPlan;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** يربط خطة الورد ببيانات المصحف (أول صفحة لكل جزء). */
public final class PrayerPlanHelper {
    private PrayerPlanHelper() {
    }

    public static int[] pagesFor(Context c, int days, int day) {
        int[] juz = null;
        try (InputStream in = c.getAssets().open("mushaf-meta.json")) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            MushafMeta meta = MushafMeta.parse(new String(bos.toByteArray(), StandardCharsets.UTF_8));
            if (meta.hasJuzIndex()) {
                juz = new int[30];
                for (int i = 0; i < 30; i++) {
                    juz[i] = meta.firstPageOfJuz(i + 1);
                }
            }
        } catch (Exception ignored) {
        }
        return RamadanPlan.pagesForDay(days, day, juz);
    }
}
