package com.csm.mushafi.prayer;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.os.IBinder;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import com.csm.mushafi.R;

import java.util.Locale;

/** ينطق الصلاة على النبي صوتياً عبر محرّك النطق في الجهاز (يتطلب صوتاً عربياً مثبّتاً). */
public class SalawatVoiceService extends Service implements TextToSpeech.OnInitListener {
    private TextToSpeech tts;
    private android.media.MediaPlayer player;

    /** ملف صوت الصلاة على النبي الذي اختاره المستخدم (اختياري). */
    public static java.io.File customFile(android.content.Context c) {
        return new java.io.File(c.getFilesDir(), "salawat_voice.audio");
    }
    private String text;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notifier.ensureChannels(this);
        Notification n = new NotificationCompat.Builder(this, Notifier.CH_ADHAN)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.notif_salawat_title))
                .setOngoing(true)
                .build();
        ServiceCompat.startForeground(this, Notifier.ID_SALAWAT_VOICE, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        text = intent == null ? null : intent.getStringExtra("text");
        if (text == null || text.isEmpty()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        java.io.File custom = customFile(this);
        if (custom.isFile()) {
            try {
                player = new android.media.MediaPlayer();
                player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                player.setDataSource(custom.getAbsolutePath());
                player.setOnCompletionListener(mp -> stopSelf());
                player.setOnErrorListener((mp, w, e) -> {
                    stopSelf();
                    return true;
                });
                player.setOnPreparedListener(android.media.MediaPlayer::start);
                player.prepareAsync();
                return START_NOT_STICKY;
            } catch (Exception e) {
                // الملف تالف: ننتقل للنطق الآلي
            }
        }
        try {
            player = android.media.MediaPlayer.create(this, R.raw.salawat_default,
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                    ((android.media.AudioManager) getSystemService(AUDIO_SERVICE)).generateAudioSessionId());
            if (player != null) {
                player.setOnCompletionListener(mp -> stopSelf());
                player.setOnErrorListener((mp, w, e) -> {
                    stopSelf();
                    return true;
                });
                player.start();
                return START_NOT_STICKY;
            }
        } catch (RuntimeException ignored) {
            // يتابع إلى النطق الآلي
        }
        if (tts != null) {
            tts.shutdown();
        }
        tts = new TextToSpeech(this, this);
        return START_NOT_STICKY;
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS || tts == null) {
            stopSelf();
            return;
        }
        int r = tts.setLanguage(new Locale("ar"));
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            stopSelf();
            return;
        }
        tts.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
        tts.setSpeechRate(0.85f);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String id) {
            }

            @Override
            public void onDone(String id) {
                stopSelf();
            }

            @Override
            public void onError(String id) {
                stopSelf();
            }
        });
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "salawat");
    }

    @Override
    public void onDestroy() {
        if (player != null) {
            player.release();
            player = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
