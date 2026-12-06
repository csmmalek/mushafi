package com.csm.mushafi.stats;

import android.content.Context;

/** هدف القراءة اليومي بالصفحات (١–٦٠٤)، الافتراضي ٥. */
public final class DailyGoal {

    public static final int DEFAULT = 5;
    public static final int MAX = 604;

    private DailyGoal() {
    }

    public static int clamp(int v) {
        return Math.max(1, Math.min(MAX, v));
    }

    public static int get(Context c) {
        return clamp(c.getSharedPreferences("goal_prefs", Context.MODE_PRIVATE).getInt("daily_pages", DEFAULT));
    }

    public static void set(Context c, int pages) {
        c.getSharedPreferences("goal_prefs", Context.MODE_PRIVATE).edit().putInt("daily_pages", clamp(pages)).apply();
    }
}
