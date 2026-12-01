package com.csm.mushafi.prayer;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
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
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import com.csm.mushafi.R;

/**
 * فقاعة جانبية فوق التطبيقات: تدخل من حافة الشاشة كفقاعة هلال ذهبية ثم تتمدد لتعرض الدعاء
 * 5–10 ثوانٍ حسب طوله، ثم تنكمش وتختفي. اللمس عليها يغلقها.
 */
public class OverlayService extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private View view;
    private Runnable remove;
    private boolean leaving;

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
        leaving = false;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.HORIZONTAL);
        bubble.setGravity(Gravity.CENTER_VERTICAL);
        bubble.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF01B1445);
        bg.setCornerRadius(32 * d);
        bg.setStroke((int) (1.2f * d), 0xFFF5C65A);
        bubble.setBackground(bg);
        bubble.setElevation(8 * d);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ornament_crescent_gold);
        int ip = (int) (8 * d);
        icon.setPadding(ip, ip, ip, ip);
        bubble.addView(icon, new LinearLayout.LayoutParams((int) (56 * d), (int) (56 * d)));

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFFFFF6E0);
        tv.setTextSize(16);
        tv.setLineSpacing(0, 1.25f);
        tv.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        tv.setPadding(0, (int) (10 * d), (int) (18 * d), (int) (10 * d));
        int textW = (int) Math.min(getResources().getDisplayMetrics().widthPixels * 0.72f, 300 * d);
        bubble.addView(tv, new LinearLayout.LayoutParams(textW, LinearLayout.LayoutParams.WRAP_CONTENT));

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = (int) (6 * d);
        lp.y = (int) (140 * d);
        bubble.setOnClickListener(v -> leave());
        try {
            wm.addView(bubble, lp);
            view = bubble;
        } catch (RuntimeException e) {
            stopSelf();
            return;
        }
        // الفقاعة تمتد من حافتها اليمنى: pivot عند الطرف الأيمن
        bubble.setPivotX(0f);
        bubble.post(() -> {
            bubble.setPivotX(bubble.getWidth());
            bubble.setPivotY(bubble.getHeight() / 2f);
            if (com.csm.mushafi.view.Motion.reduced(this)) {
                bubble.setAlpha(1f);
                return;
            }
            bubble.setAlpha(0f);
            bubble.setScaleX(0.25f);
            bubble.setTranslationX(60 * d);
            AnimatorSet in = new AnimatorSet();
            ObjectAnimator a = ObjectAnimator.ofFloat(bubble, View.ALPHA, 0f, 1f).setDuration(200);
            ObjectAnimator t = ObjectAnimator.ofFloat(bubble, View.TRANSLATION_X, 60 * d, 0f).setDuration(380);
            ObjectAnimator s = ObjectAnimator.ofFloat(bubble, View.SCALE_X, 0.25f, 1f).setDuration(460);
            s.setInterpolator(new OvershootInterpolator(1.1f));
            in.playTogether(a, t, s);
            in.start();
        });
        remove = this::leave;
        handler.postDelayed(remove, DuaPicker.durationMs(text) + 460);
    }

    private void leave() {
        if (leaving) {
            return;
        }
        leaving = true;
        if (view == null || com.csm.mushafi.view.Motion.reduced(this)) {
            stopSelf();
            return;
        }
        float d = getResources().getDisplayMetrics().density;
        AnimatorSet out = new AnimatorSet();
        out.playTogether(
                ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f).setDuration(260),
                ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 0.25f).setDuration(280),
                ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0f, 60 * d).setDuration(280));
        out.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                stopSelf();
            }
        });
        out.start();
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
