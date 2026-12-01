package com.csm.mushafi.widget;

import android.content.Context;

import com.csm.mushafi.SurahNames;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** آية اليوم: اختيار ثابت لكل تاريخ من نص المصحف المحمّل (quran-simple.txt) دون تعديل عليه. */
public final class DailyAyah {
    private DailyAyah() {
    }

    public static String pick(Context c, LocalDate date) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("quran-simple.txt"), StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) {
                String[] p = l.split("\\|", 3);
                if (p.length == 3 && p[2].length() >= 30 && p[2].length() <= 110) {
                    lines.add(l);
                }
            }
        } catch (Exception e) {
            return null;
        }
        if (lines.isEmpty()) {
            return null;
        }
        long h = date.toEpochDay() * 2654435761L;
        int idx = (int) Math.floorMod(h >>> 3, (long) lines.size());
        String[] p = lines.get(idx).split("\\|", 3);
        String name = SurahNames.name(c, Integer.parseInt(p[0]));
        return "﴿" + p[2] + "﴾\n" + name + " : " + p[1];
    }
}
