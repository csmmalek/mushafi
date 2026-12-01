package com.csm.mushafi.prayer;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import com.csm.mushafi.R;

import java.io.File;

/** يشغّل ملف الأذان المحمّل ثم يتوقف. */
public class AdhanService extends Service {
    public static final String ACTION_STOP = "com.csm.mushafi.ADHAN_STOP";
    private MediaPlayer player;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            finish();
            return START_NOT_STICKY;
        }
        int idx = intent == null ? 0 : intent.getIntExtra("idx", 0);
        String path = intent == null ? null : intent.getStringExtra("file");
        Notifier.ensureChannels(this);
        Intent stop = new Intent(this, AdhanService.class).setAction(ACTION_STOP);
        Notification n = new NotificationCompat.Builder(this, Notifier.CH_ADHAN)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.notif_prayer_title, Notifier.prayerName(this, idx)))
                .setContentText(getString(R.string.notif_adhan_playing))
                .setOngoing(true)
                .addAction(0, getString(R.string.adhan_stop), android.app.PendingIntent.getService(this, 31, stop,
                        android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT))
                .build();
        ServiceCompat.startForeground(this, Notifier.ID_ADHAN, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        if (path == null || !new File(path).isFile()) {
            finish();
            return START_NOT_STICKY;
        }
        release();
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setDataSource(path);
            player.setOnCompletionListener(mp -> finish());
            player.setOnErrorListener((mp, w, e) -> {
                finish();
                return true;
            });
            player.setOnPreparedListener(MediaPlayer::start);
            player.prepareAsync();
        } catch (Exception e) {
            finish();
        }
        return START_NOT_STICKY;
    }

    private void release() {
        if (player != null) {
            try {
                player.release();
            } catch (RuntimeException ignored) {
            }
            player = null;
        }
    }

    private void finish() {
        release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
