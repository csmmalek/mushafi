package com.csm.mushafi.stats;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** إحصاءات القراءة المحلية: صفحات مختلفة لكل يوم، وسلسلة الأيام المتتالية. لا تغادر الجهاز. */
public final class ReadingStats {
    private static final String FILE = "reading_stats";
    private static final String DAYS = "days";

    private final SharedPreferences p;

    public ReadingStats(Context c) {
        p = c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** يسجّل أن [page] قُرئت اليوم (مرة واحدة لكل صفحة في اليوم). */
    public void recordPage(int page) {
        recordPage(page, LocalDate.now());
    }

    void recordPage(int page, LocalDate today) {
        String day = today.toString();
        Set<String> pages = new HashSet<>(p.getStringSet("p:" + day, new HashSet<>()));
        if (!pages.add(String.valueOf(page))) {
            return;
        }
        Set<String> days = new HashSet<>(p.getStringSet(DAYS, new HashSet<>()));
        days.add(day);
        SharedPreferences.Editor e = p.edit();
        e.putStringSet("p:" + day, pages);
        e.putInt("n:" + day, pages.size());
        e.putStringSet(DAYS, days);
        // نحتفظ بقوائم الصفحات لليوم الحالي فقط
        for (String k : p.getAll().keySet()) {
            if (k.startsWith("p:") && !k.equals("p:" + day)) {
                e.remove(k);
            }
        }
        e.apply();
    }

    public Set<LocalDate> days() {
        Set<LocalDate> out = new HashSet<>();
        for (String s : p.getStringSet(DAYS, new HashSet<>())) {
            try {
                out.add(LocalDate.parse(s));
            } catch (RuntimeException ignored) {
                // قيمة تالفة: تُتجاهل
            }
        }
        return out;
    }

    public int pagesOn(LocalDate d) {
        return p.getInt("n:" + d, 0);
    }

    public int pagesInLastDays(int n, LocalDate today) {
        int sum = 0;
        for (int i = 0; i < n; i++) {
            sum += pagesOn(today.minusDays(i));
        }
        return sum;
    }

    public int totalPages() {
        int sum = 0;
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            if (e.getKey().startsWith("n:") && e.getValue() instanceof Integer) {
                sum += (Integer) e.getValue();
            }
        }
        return sum;
    }
}
