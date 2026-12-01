package com.csm.mushafi.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.RemoteViews;

import com.csm.mushafi.PrayerActivity;
import com.csm.mushafi.R;
import com.csm.mushafi.calendar.HijriCalendar;
import com.csm.mushafi.prayer.Notifier;
import com.csm.mushafi.prayer.PrayerPrefs;
import com.csm.mushafi.prayer.PrayerScheduler;
import com.csm.mushafi.quran.ArabicDigits;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Date;
import java.util.Locale;

/** ويدجت الشاشة الرئيسية: الصلاة التالية بعدّاد حيّ، التاريخ الهجري، وآية اليوم. */
public class PrayerWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) {
            mgr.updateAppWidget(id, build(context));
        }
    }

    public static void refresh(Context c) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(c);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(c, PrayerWidgetProvider.class));
        for (int id : ids) {
            mgr.updateAppWidget(id, build(c));
        }
    }

    static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_prayer);
        PrayerPrefs p = new PrayerPrefs(c);
        LocalDate today = LocalDate.now();
        v.setTextViewText(R.id.w_hijri, ArabicDigits.format(HijriCalendar.day(today)) + " "
                + HijriCalendar.monthName(HijriCalendar.month(today)) + " "
                + ArabicDigits.format(HijriCalendar.year(today)) + " هـ");
        long now = System.currentTimeMillis();
        long[] next = PrayerScheduler.next(p, now, false);
        if (next == null) {
            v.setTextViewText(R.id.w_prayer, c.getString(R.string.prayer_no_location));
            v.setTextViewText(R.id.w_time, "");
            v.setViewVisibility(R.id.w_countdown, android.view.View.GONE);
        } else {
            v.setTextViewText(R.id.w_prayer, Notifier.prayerName(c, (int) next[0]));
            SimpleDateFormat f = new SimpleDateFormat("h:mm", new Locale("ar"));
            v.setTextViewText(R.id.w_time, f.format(new Date(next[1])));
            v.setViewVisibility(R.id.w_countdown, android.view.View.VISIBLE);
            v.setChronometerCountDown(R.id.w_countdown, true);
            v.setChronometer(R.id.w_countdown, SystemClock.elapsedRealtime() + (next[1] - now), null, true);
        }
        String ayah = DailyAyah.pick(c, today);
        v.setTextViewText(R.id.w_ayah, ayah == null ? "" : ayah);
        Intent open = new Intent(c, PrayerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 7, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }
}
