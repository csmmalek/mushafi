package com.csm.mushafi.plan;

/** يوزّع المصحف (604 صفحات) على أيام الورد؛ في 30 يوماً يكون لكل يوم جزء. */
public final class RamadanPlan {
    public static final int PAGES = 604;

    private RamadanPlan() {
    }

    /**
     * صفحات اليوم {أول، آخر} (1-based) أو null خارج الخطة.
     * juzFirstPages: أول صفحة لكل جزء (30 عنصراً) أو null.
     */
    public static int[] pagesForDay(int days, int day, int[] juzFirstPages) {
        if (days < 1 || day < 1 || day > days) {
            return null;
        }
        if (days == 30 && juzFirstPages != null && juzFirstPages.length == 30) {
            int start = juzFirstPages[day - 1];
            int end = day == 30 ? PAGES : juzFirstPages[day] - 1;
            return new int[]{start, end};
        }
        int per = (PAGES + days - 1) / days;
        int start = (day - 1) * per + 1;
        if (start > PAGES) {
            return null;
        }
        return new int[]{start, Math.min(PAGES, day * per)};
    }
}
