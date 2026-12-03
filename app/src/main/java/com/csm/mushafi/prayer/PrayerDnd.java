package com.csm.mushafi.prayer;

import android.app.NotificationManager;
import android.content.Context;

/**
 * كتم الإشعارات بعد الأذان بدقائق ثم إعادة الوضع السابق.
 * لا يبدأ الكتم مع الأذان نفسه حتى لا يُمنع صوته؛ ويلزم أن يمنح المستخدم إذن «عدم الإزعاج».
 */
public final class PrayerDnd {
    static final int RC_ON = 30;
    static final int RC_OFF = 31;
    private static final long AFTER_ADHAN_MS = 4 * 60_000L;

    private PrayerDnd() {
    }

    public static boolean hasAccess(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        return nm != null && nm.isNotificationPolicyAccessGranted();
    }

    /** يُستدعى عند دخول وقت الصلاة. */
    static void scheduleAround(Context c) {
        PrayerPrefs p = new PrayerPrefs(c);
        if (!p.dndOn() || !hasAccess(c)) {
            return;
        }
        long on = System.currentTimeMillis() + AFTER_ADHAN_MS;
        PrayerScheduler.scheduleOneShot(c, PrayerScheduler.ACTION_DND_ON, RC_ON, on);
        PrayerScheduler.scheduleOneShot(c, PrayerScheduler.ACTION_DND_OFF, RC_OFF, on + p.dndMinutes() * 60_000L);
    }

    static void start(Context c) {
        PrayerPrefs p = new PrayerPrefs(c);
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || !p.dndOn() || !hasAccess(c)) {
            return;
        }
        int current = nm.getCurrentInterruptionFilter();
        if (current == NotificationManager.INTERRUPTION_FILTER_ALARMS || current == NotificationManager.INTERRUPTION_FILTER_NONE) {
            return; // المستخدم في وضع أشد أصلاً؛ لا نغيّره ولا نعيده
        }
        p.setDndPrevFilter(current);
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS);
    }

    static void stop(Context c) {
        PrayerPrefs p = new PrayerPrefs(c);
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        int prev = p.dndPrevFilter();
        if (nm == null || prev < 0 || !hasAccess(c)) {
            return;
        }
        // نعيد الوضع فقط إن كان لا يزال الذي ضبطناه نحن
        if (nm.getCurrentInterruptionFilter() == NotificationManager.INTERRUPTION_FILTER_ALARMS) {
            nm.setInterruptionFilter(prev);
        }
        p.setDndPrevFilter(-1);
    }
}
