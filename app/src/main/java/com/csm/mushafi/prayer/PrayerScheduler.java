package com.csm.mushafi.prayer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.TimeZone;

/** جدولة منبّهات الصلاة والتذكيرات، وإعادة جدولتها بعد إعادة التشغيل وتغيّر الوقت. */
public final class PrayerScheduler {
    public static final String ACTION_PRAYER = "com.csm.mushafi.PRAYER";
    public static final String ACTION_SALAWAT = "com.csm.mushafi.SALAWAT";
    public static final String ACTION_DUA = "com.csm.mushafi.DUA";
    public static final String ACTION_WIRD = "com.csm.mushafi.WIRD";
    public static final String ACTION_WIDGET = "com.csm.mushafi.WIDGET";
    public static final String ACTION_DND_ON = "com.csm.mushafi.DND_ON";
    public static final String ACTION_DND_OFF = "com.csm.mushafi.DND_OFF";

    private static final int RC_PRAYER = 21;
    private static final int RC_SALAWAT = 22;
    private static final int RC_DUA = 23;
    private static final int RC_WIRD = 24;
    private static final int RC_WIDGET = 25;

    /** لا تذكيرات (صلاة على النبي/أدعية عائمة) بين هذه الساعات المحلية. */
    public static final int QUIET_FROM_HOUR = 23;
    public static final int QUIET_TO_HOUR = 5;

    private PrayerScheduler() {
    }

    public static void rescheduleAll(Context c) {
        schedulePrayer(c);
        scheduleReminder(c, ACTION_SALAWAT, RC_SALAWAT, new PrayerPrefs(c).salawatMinutes());
        scheduleReminder(c, ACTION_DUA, RC_DUA, new PrayerPrefs(c).duaMinutes());
        scheduleWird(c);
        scheduleWidget(c);
        com.csm.mushafi.widget.PrayerWidgetProvider.refresh(c);
    }

    /** تذكير الورد اليومي في الوقت المحدد من الخطة. */
    public static void scheduleWird(Context c) {
        com.csm.mushafi.plan.PlanPrefs plan = new com.csm.mushafi.plan.PlanPrefs(c);
        int m = plan.reminderMinutes();
        if (!plan.active() || m < 0) {
            cancel(c, ACTION_WIRD, RC_WIRD);
            return;
        }
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, m / 60);
        cal.set(Calendar.MINUTE, m % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        set(c, intent(c, ACTION_WIRD), RC_WIRD, cal.getTimeInMillis(), false);
    }

    /** يحدّث الويدجت عند دخول وقت الصلاة التالية (أياً كانت). */
    public static void scheduleWidget(Context c) {
        long[] n = next(new PrayerPrefs(c), System.currentTimeMillis(), false);
        if (n == null) {
            cancel(c, ACTION_WIDGET, RC_WIDGET);
            return;
        }
        set(c, intent(c, ACTION_WIDGET), RC_WIDGET, n[1] + 2000, false);
    }

    /** الصلاة التالية: {الفهرس، الوقت}، أو null بلا موقع. onlyAlerts يقتصر على المفعّلة. */
    public static long[] next(PrayerPrefs p, long now, boolean onlyAlerts) {
        if (!p.hasLocation()) {
            return null;
        }
        TimeZone tz = TimeZone.getDefault();
        Calendar cal = Calendar.getInstance(tz);
        cal.setTimeInMillis(now);
        long[] best = null;
        for (int add = 0; add <= 1; add++) {
            long[] t = timesFor(p, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH));
            if (t != null) {
                for (int i = 0; i < PrayerTimes.COUNT; i++) {
                    if (t[i] > now + 1000 && (!onlyAlerts || p.alertOn(i)) && (best == null || t[i] < best[1])) {
                        best = new long[]{i, t[i]};
                    }
                }
            }
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        return best;
    }

    /** أوقات اليوم مع التعديلات اليدوية. */
    public static long[] timesFor(PrayerPrefs p, int y, int m, int d) {
        long[] t = PrayerTimes.compute(y, m, d, p.lat(), p.lon(), TimeZone.getDefault(), p.method(), p.asrFactor());
        return applyOffsets(t, p.offsets());
    }

    public static long[] applyOffsets(long[] t, int[] offsetMinutes) {
        if (t == null) {
            return null;
        }
        long[] r = new long[t.length];
        for (int i = 0; i < t.length; i++) {
            r[i] = t[i] + (i < offsetMinutes.length ? offsetMinutes[i] : 0) * 60_000L;
        }
        return r;
    }

    public static void schedulePrayer(Context c) {
        PrayerPrefs p = new PrayerPrefs(c);
        long[] n = next(p, System.currentTimeMillis(), true);
        if (n == null) {
            cancel(c, ACTION_PRAYER, RC_PRAYER);
            return;
        }
        Intent i = intent(c, ACTION_PRAYER).putExtra("idx", (int) n[0]).putExtra("time", n[1]);
        set(c, i, RC_PRAYER, n[1], true);
    }

    static void scheduleReminder(Context c, String action, int rc, int minutes) {
        if (minutes <= 0) {
            cancel(c, action, rc);
            return;
        }
        long at = afterQuietHours(System.currentTimeMillis() + minutes * 60_000L);
        set(c, intent(c, action), rc, at, false);
    }

    /** إن وقع الموعد في ساعات الهدوء يُؤجَّل إلى نهايتها. */
    public static long afterQuietHours(long t) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(t);
        int h = cal.get(Calendar.HOUR_OF_DAY);
        if (h >= QUIET_FROM_HOUR) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        } else if (h >= QUIET_TO_HOUR) {
            return t;
        }
        cal.set(Calendar.HOUR_OF_DAY, QUIET_TO_HOUR);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    /** منبّه لمرة واحدة في وقت محدّد (يُستعمل لبدء/إنهاء الصامت). */
    static void scheduleOneShot(Context c, String action, int rc, long at) {
        set(c, intent(c, action), rc, at, false);
    }

    private static Intent intent(Context c, String action) {
        return new Intent(c, PrayerReceiver.class).setAction(action);
    }

    private static PendingIntent pending(Context c, Intent i, int rc) {
        return PendingIntent.getBroadcast(c, rc, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static boolean canExact(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
    }

    private static void set(Context c, Intent i, int rc, long at, boolean exact) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = pending(c, i, rc);
        try {
            if (exact && canExact(c)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    private static void cancel(Context c, String action, int rc) {
        c.getSystemService(AlarmManager.class).cancel(pending(c, intent(c, action), rc));
    }
}
