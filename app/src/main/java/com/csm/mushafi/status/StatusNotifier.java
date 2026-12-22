package com.csm.mushafi.status;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.csm.mushafi.R;
import com.csm.mushafi.prayer.Notifier;

import java.io.File;

/** إشعار «آية اليوم جاهزة»: الضغط عليه يفتح واتساب والصورة جاهزة للنشر في الحالة. */
final class StatusNotifier {
    static final String CHANNEL = "status_daily";
    static final int NOTIF_ID = 4120;

    private StatusNotifier() {
    }

    /** يعيد true إن عُرض الإشعار فعلاً (لا يُعرض دون إذن الإشعارات). */
    static boolean post(Context c, File image) {
        if (!Notifier.canPost(c)) {
            return false;
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,
                c.getString(R.string.channel_status), NotificationManager.IMPORTANCE_DEFAULT));

        Intent open = new Intent(c, StatusShareActivity.class)
                .putExtra(StatusShareActivity.EXTRA_PATH, image.getAbsolutePath())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, NOTIF_ID, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 2;
        Bitmap preview = BitmapFactory.decodeFile(image.getAbsolutePath(), o);

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(c.getString(R.string.status_notif_title))
                .setContentText(c.getString(R.string.status_notif_text))
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pi);
        if (preview != null) {
            b.setLargeIcon(preview);
            b.setStyle(new NotificationCompat.BigPictureStyle().bigPicture(preview).bigLargeIcon((Bitmap) null));
        }
        Notification n = b.build();
        NotificationManagerCompat.from(c).notify(NOTIF_ID, n);
        return true;
    }
}
