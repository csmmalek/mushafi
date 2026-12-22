package com.csm.mushafi.status;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.Calendar;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

/**
 * يجدول تجهيز آية اليوم يومياً. العمل مشروط بوجود اتصال بالإنترنت: إن حلّ الوقت دون اتصال
 * ينتظر النظام حتى يعود الاتصال ثم ينفّذه (مرة واحدة في اليوم). يبقى الجدول بعد إعادة التشغيل.
 */
public final class StatusScheduler {
    static final String WORK_NAME = "mushafi-status-daily";

    private StatusScheduler() {
    }

    /** المهلة بالملّي ثانية حتى أقرب وقت قادم (بعد الآن تماماً) من دقائق اليوم المعطاة. */
    public static long delayMillis(long nowMs, int minutesOfDay, TimeZone tz) {
        Calendar cal = Calendar.getInstance(tz);
        cal.setTimeInMillis(nowMs);
        cal.set(Calendar.HOUR_OF_DAY, minutesOfDay / 60);
        cal.set(Calendar.MINUTE, minutesOfDay % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= nowMs) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        return cal.getTimeInMillis() - nowMs;
    }

    /** عند فتح التطبيق: يضمن وجود جدول فعّال دون تأخير جدول قائم، أو يلغيه إن كانت الميزة مغلقة. */
    public static void ensure(Context c) {
        Context app = c.getApplicationContext();
        if (!new StatusPrefs(app).enabled()) {
            WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME);
            return;
        }
        enqueue(app, ExistingWorkPolicy.KEEP);
    }

    /** بعد تغيير الإعدادات (تفعيل أو وقت جديد): يعيد الجدولة من الصفر. */
    public static void reschedule(Context c) {
        Context app = c.getApplicationContext();
        if (!new StatusPrefs(app).enabled()) {
            WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME);
            return;
        }
        enqueue(app, ExistingWorkPolicy.REPLACE);
    }

    /** يُستدعى من العامل بعد انتهائه ليجدول الغد. */
    static void scheduleNext(Context c) {
        Context app = c.getApplicationContext();
        if (new StatusPrefs(app).enabled()) {
            enqueue(app, ExistingWorkPolicy.REPLACE);
        }
    }

    private static void enqueue(Context app, ExistingWorkPolicy policy) {
        long delay = delayMillis(System.currentTimeMillis(), new StatusPrefs(app).minutes(), TimeZone.getDefault());
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(StatusWorker.class)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build();
        WorkManager.getInstance(app).enqueueUniqueWork(WORK_NAME, policy, req);
    }
}
