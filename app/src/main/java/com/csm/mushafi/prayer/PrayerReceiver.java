package com.csm.mushafi.prayer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import com.csm.mushafi.R;

/** يستقبل منبّهات الصلاة والتذكيرات، ويعيد الجدولة بعد إعادة التشغيل أو تغيّر الوقت. */
public class PrayerReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) {
            return;
        }
        switch (action) {
            case PrayerScheduler.ACTION_PRAYER:
                onPrayer(context, intent.getIntExtra("idx", -1), intent.getLongExtra("time", 0));
                break;
            case PrayerScheduler.ACTION_SALAWAT:
                onSalawat(context);
                break;
            case PrayerScheduler.ACTION_DUA:
                onDua(context);
                break;
            case PrayerScheduler.ACTION_WIRD:
                onWird(context);
                break;
            case PrayerScheduler.ACTION_DND_ON:
                PrayerDnd.start(context);
                break;
            case PrayerScheduler.ACTION_DND_OFF:
                PrayerDnd.stop(context);
                break;
            case PrayerScheduler.ACTION_WIDGET:
                PrayerScheduler.scheduleWidget(context);
                com.csm.mushafi.widget.PrayerWidgetProvider.refresh(context);
                break;
            default:
                PrayerScheduler.rescheduleAll(context);
                break;
        }
    }

    private void onPrayer(Context c, int idx, long time) {
        PrayerScheduler.schedulePrayer(c);
        if (idx < 0 || idx >= PrayerTimes.COUNT) {
            return;
        }
        // منبّه تأخّر كثيراً (الجهاز كان مطفأً مثلاً): لا نُصدر أذاناً بعد فوات وقته
        if (System.currentTimeMillis() - time > 10 * 60_000L) {
            return;
        }
        if (idx != PrayerTimes.SUNRISE) {
            PrayerDnd.scheduleAround(c);
        }
        PrayerPrefs p = new PrayerPrefs(c);
        String id = idx == PrayerTimes.FAJR && !p.adhanFajrId().isEmpty() ? p.adhanFajrId() : p.adhanId();
        AdhanCatalogue.Entry e = AdhanCatalogue.find(c, id);
        if (idx != PrayerTimes.SUNRISE && e != null && AdhanCatalogue.isDownloaded(c, e)) {
            try {
                c.startForegroundService(new Intent(c, AdhanService.class)
                        .putExtra("idx", idx).putExtra("file", AdhanCatalogue.file(c, e).getAbsolutePath()));
                return;
            } catch (RuntimeException ignored) {
                // نظام يمنع بدء الخدمة من الخلفية: نكتفي بإشعار بنغمته
            }
        }
        Notifier.notifyPrayer(c, idx);
    }

    private void onSalawat(Context c) {
        PrayerPrefs p = new PrayerPrefs(c);
        PrayerScheduler.scheduleReminder(c, PrayerScheduler.ACTION_SALAWAT, 22, p.salawatMinutes());
        String text = DuaPicker.salawatText(c);
        if (p.salawatVoice() && text != null) {
            try {
                c.startForegroundService(new Intent(c, SalawatVoiceService.class)
                        .putExtra("text", DuaPicker.shortSalawat(text)));
            } catch (RuntimeException ignored) {
                // يبقى الإشعار المكتوب
            }
        }
        if (text != null) {
            Notifier.notifyText(c, Notifier.ID_SALAWAT, c.getString(R.string.notif_salawat_title), text);
        }
    }

    private void onDua(Context c) {
        PrayerPrefs p = new PrayerPrefs(c);
        PrayerScheduler.scheduleReminder(c, PrayerScheduler.ACTION_DUA, 23, p.duaMinutes());
        String text = DuaPicker.randomDua(c);
        if (text == null) {
            return;
        }
        if (Settings.canDrawOverlays(c)) {
            try {
                c.startForegroundService(new Intent(c, OverlayService.class).putExtra("text", text));
                return;
            } catch (RuntimeException ignored) {
                // لا يمكن بدء الخدمة من الخلفية: نعرضه كإشعار
            }
        }
        Notifier.notifyText(c, Notifier.ID_DUA, c.getString(R.string.notif_dua_title), text);
    }

    private void onWird(Context c) {
        PrayerScheduler.scheduleWird(c);
        com.csm.mushafi.plan.PlanPrefs plan = new com.csm.mushafi.plan.PlanPrefs(c);
        if (!plan.active()) {
            return;
        }
        int day = plan.dayIndex(java.time.LocalDate.now());
        if (day < 1 || day > plan.days() || plan.isDone(day)) {
            return;
        }
        int[] pages = com.csm.mushafi.PrayerPlanHelper.pagesFor(c, plan.days(), day);
        if (pages == null) {
            return;
        }
        String text = c.getString(R.string.wird_notif_text, com.csm.mushafi.quran.ArabicDigits.format(day),
                com.csm.mushafi.quran.ArabicDigits.format(pages[0]), com.csm.mushafi.quran.ArabicDigits.format(pages[1]));
        Intent open = new Intent(c, com.csm.mushafi.PageReaderActivity.class)
                .putExtra(com.csm.mushafi.PageReaderActivity.EXTRA_PAGE, pages[0])
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Notifier.notifyOpening(c, Notifier.ID_WIRD, c.getString(R.string.wird_notif_title), text, open);
    }
}
