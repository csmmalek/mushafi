package com.csm.mushafi.prayer;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.csm.mushafi.PrayerActivity;
import com.csm.mushafi.R;

/** قنوات الإشعارات وبناء إشعارات الصلاة والتذكير. */
public final class Notifier {
    public static final String CH_PRAYER = "prayer_alert";
    public static final String CH_ADHAN = "prayer_adhan";
    public static final String CH_REMIND = "remind";
    public static final String CH_OVERLAY = "overlay_dua";

    public static final int ID_PRAYER = 4101;
    public static final int ID_ADHAN = 4102;
    public static final int ID_SALAWAT = 4103;
    public static final int ID_OVERLAY = 4104;
    public static final int ID_DUA = 4105;
    public static final int ID_SALAWAT_VOICE = 4106;
    public static final int ID_WIRD = 4107;

    private Notifier() {
    }

    public static void ensureChannels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel prayer = new NotificationChannel(CH_PRAYER,
                c.getString(R.string.channel_prayer), NotificationManager.IMPORTANCE_HIGH);
        prayer.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
        nm.createNotificationChannel(prayer);
        NotificationChannel adhan = new NotificationChannel(CH_ADHAN,
                c.getString(R.string.channel_adhan), NotificationManager.IMPORTANCE_LOW);
        adhan.setSound(null, null);
        nm.createNotificationChannel(adhan);
        NotificationChannel remind = new NotificationChannel(CH_REMIND,
                c.getString(R.string.channel_remind), NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(remind);
        NotificationChannel overlay = new NotificationChannel(CH_OVERLAY,
                c.getString(R.string.channel_overlay), NotificationManager.IMPORTANCE_LOW);
        overlay.setSound(null, null);
        nm.createNotificationChannel(overlay);
    }

    public static boolean canPost(Context c) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    private static PendingIntent open(Context c) {
        Intent i = new Intent(c, PrayerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static String prayerName(Context c, int index) {
        return c.getResources().getStringArray(R.array.prayer_names)[index];
    }

    /** إشعار وقت الصلاة (بنغمة الإشعار الافتراضية). */
    public static void notifyPrayer(Context c, int index) {
        if (!canPost(c)) {
            return;
        }
        ensureChannels(c);
        String name = prayerName(c, index);
        Notification n = new NotificationCompat.Builder(c, CH_PRAYER)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(c.getString(index == PrayerTimes.SUNRISE ? R.string.notif_sunrise : R.string.notif_prayer_title, name))
                .setContentText(c.getString(R.string.notif_prayer_text))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(open(c))
                .build();
        NotificationManagerCompat.from(c).notify(ID_PRAYER, n);
    }

    public static void notifyText(Context c, int id, String title, String text) {
        notifyOpening(c, id, title, text, null);
    }

    public static void notifyOpening(Context c, int id, String title, String text, Intent target) {
        if (!canPost(c)) {
            return;
        }
        ensureChannels(c);
        Notification n = new NotificationCompat.Builder(c, CH_REMIND)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(target == null ? open(c)
                        : PendingIntent.getActivity(c, id, target, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .build();
        NotificationManagerCompat.from(c).notify(id, n);
    }
}
