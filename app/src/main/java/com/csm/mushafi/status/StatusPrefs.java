package com.csm.mushafi.status;

import android.content.Context;
import android.content.SharedPreferences;

/** إعدادات نشر آية اليوم في حالة واتساب: التفعيل ووقت التجهيز وآخر يوم جُهِّزت فيه الآية. */
public final class StatusPrefs {
    private static final String FILE = "status_prefs";
    private static final String K_ENABLED = "enabled";
    private static final String K_MINUTES = "minutes";
    private static final String K_LAST = "last_date";

    /** الوقت الافتراضي للتجهيز: ٨:٠٠ صباحاً. */
    public static final int DEFAULT_MINUTES = 8 * 60;

    private final SharedPreferences sp;

    public StatusPrefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean enabled() {
        return sp.getBoolean(K_ENABLED, false);
    }

    public void setEnabled(boolean on) {
        sp.edit().putBoolean(K_ENABLED, on).apply();
    }

    /** دقائق اليوم (٠..١٤٣٩) التي يجهّز فيها التطبيق الصورة. */
    public int minutes() {
        int m = sp.getInt(K_MINUTES, DEFAULT_MINUTES);
        return (m < 0 || m > 1439) ? DEFAULT_MINUTES : m;
    }

    public void setMinutes(int minutesOfDay) {
        sp.edit().putInt(K_MINUTES, Math.max(0, Math.min(1439, minutesOfDay))).apply();
    }

    /** تاريخ آخر يوم جُهِّزت له الآية (yyyy-MM-dd)، لمنع التكرار في اليوم نفسه. */
    public String lastDate() {
        return sp.getString(K_LAST, "");
    }

    public void setLastDate(String date) {
        sp.edit().putString(K_LAST, date).apply();
    }
}
