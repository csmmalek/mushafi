package com.csm.mushafi.stats;

import java.time.LocalDate;
import java.util.Set;

/** حساب سلسلة أيام القراءة المتتالية (منطق صرف قابل للاختبار). */
public final class StreakMath {
    private StreakMath() {
    }

    /** السلسلة الحالية: تُحتسب من اليوم، وإن لم يُقرأ اليوم بعد فمن أمس حتى لا تنكسر قبل نهاية اليوم. */
    public static int current(Set<LocalDate> days, LocalDate today) {
        LocalDate d = days.contains(today) ? today : today.minusDays(1);
        int n = 0;
        while (days.contains(d)) {
            n++;
            d = d.minusDays(1);
        }
        return n;
    }

    public static int best(Set<LocalDate> days) {
        int best = 0;
        for (LocalDate d : days) {
            if (days.contains(d.minusDays(1))) {
                continue; // ليست بداية سلسلة
            }
            int n = 0;
            LocalDate x = d;
            while (days.contains(x)) {
                n++;
                x = x.plusDays(1);
            }
            best = Math.max(best, n);
        }
        return best;
    }
}
