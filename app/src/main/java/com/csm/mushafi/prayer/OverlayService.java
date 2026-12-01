package com.csm.mushafi.prayer;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import com.csm.mushafi.R;

/** يعرض دعاءً كرسالة جانبية فوق التطبيقات 5–10 ثوانٍ حسب طوله ثم يزيلها. */
public class OverlayService extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private View view;
    private Runnable remove;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notifier.ensureChannels(this);
        Notification n = new NotificationCompat.Builder(this, Notifier.CH_OVERLAY)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.notif_dua_title))
                .build();
        ServiceCompat.startForeground(this, Notifier.ID_OVERLAY, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        String text = intent == null ? null : intent.getStringExtra("text");
        if (text == null || !Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        show(text);
        return START_NOT_STICKY;
    }

    private void show(String text) {
        hide();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        float d = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(17);
        tv.setLineSpacing(0, 1.25f);
        tv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        tv.setGravity(Gravity.CENTER);
        int pad = (int) (14 * d);
        tv.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE6103B2E);
        bg.setCornerRadius(16 * d);
        bg.setStroke((int) d, 0xFFC9A24A);
        tv.setBackground(bg);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = (int) (8 * d);
        lp.y = (int) (96 * d);
        lp.width = (int) (Math.min(getResources().getDisplayMetrics().widthPixels * 0.78f, 340 * d));
        try {
            wm.addView(tv, lp);
            view = tv;
        } catch (RuntimeException e) {
            stopSelf();
            return;
        }
        remove = this::stopSelf;
        handler.postDelayed(remove, DuaPicker.durationMs(text));
    }

    private void hide() {
        if (remove != null) {
            handler.removeCallbacks(remove);
            remove = null;
        }
        if (view != null && wm != null) {
            try {
                wm.removeView(view);
            } catch (RuntimeException ignored) {
            }
            view = null;
        }
    }

    @Override
    public void onDestroy() {
        hide();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
