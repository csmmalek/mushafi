package com.csm.mushafi.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ScrollView;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.recyclerview.widget.RecyclerView;

import com.csm.mushafi.R;
import com.csm.mushafi.ReadingPrefs;

/** مركز الحركة: نوابض طبيعية، ظهور متتابع، واحترام تفضيل تقليل الحركة وتوفير الطاقة. */
public final class Motion {
    public static final long STAGGER_MS = 45;
    public static final long ENTER_MS = 380;
    private static final float PRESS_SCALE = 0.96f;

    private Motion() {
    }

    /** الحركة معطّلة إن ألغاها المستخدم من النظام (مقياس المحرّك = 0) أو كان توفير الطاقة مفعّلاً. */
    public static boolean reduced(Context c) {
        float scale = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        PowerManager pm = c.getSystemService(PowerManager.class);
        return scale == 0f || (pm != null && pm.isPowerSaveMode()) || ReadingPrefs.reduceMotion(c);
    }

    private static SpringAnimation spring(View v, DynamicAnimation.ViewProperty prop, float to, float stiffness, float damping) {
        SpringAnimation a = new SpringAnimation(v, prop, to);
        SpringForce f = new SpringForce(to);
        f.setStiffness(stiffness);
        f.setDampingRatio(damping);
        a.setSpring(f);
        return a;
    }

    /** يرجع الزر لحجمه بنابض (ارتداد خفيف). */
    private static void springScale(View v, float to) {
        spring(v, DynamicAnimation.SCALE_X, to, SpringForce.STIFFNESS_MEDIUM, 0.55f).start();
        spring(v, DynamicAnimation.SCALE_Y, to, SpringForce.STIFFNESS_MEDIUM, 0.55f).start();
    }

    /** ضغطة بنابض على كل زر وبطاقة قابلة للنقر داخل الشجرة؛ لا يستهلك اللمس فيبقى النقر سليماً. */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachPress(View root) {
        if (reduced(root.getContext())) {
            return;
        }
        walk(root, v -> {
            if (v instanceof Button || v.getTag(R.id.motion_press) != null) {
                v.setOnTouchListener((view, e) -> {
                    int a = e.getActionMasked();
                    if (a == MotionEvent.ACTION_DOWN) {
                        springScale(view, PRESS_SCALE);
                    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                        springScale(view, 1f);
                    }
                    return false;
                });
            }
        });
    }

    /** ظهور متتابع: يرتفع كل عنصر قليلاً ويتلاشى للداخل بنابض. */
    public static void reveal(View root) {
        if (reduced(root.getContext())) {
            return;
        }
        ViewGroup column = null;
        if (root instanceof ScrollView && ((ScrollView) root).getChildCount() > 0
                && ((ScrollView) root).getChildAt(0) instanceof ViewGroup) {
            column = (ViewGroup) ((ScrollView) root).getChildAt(0);
        } else if (root instanceof ViewGroup) {
            column = (ViewGroup) root;
        }
        if (column == null) {
            return;
        }
        final float rise = column.getResources().getDisplayMetrics().density * 22;
        int i = 0;
        for (int c = 0; c < column.getChildCount(); c++) {
            View child = column.getChildAt(c);
            if (child instanceof GridLayout) {
                GridLayout g = (GridLayout) child;
                for (int k = 0; k < g.getChildCount(); k++) {
                    enter(g.getChildAt(k), i++, rise);
                }
            } else if (child.getVisibility() == View.VISIBLE) {
                enter(child, i++, rise);
            }
        }
    }

    private static void enter(View v, int index, float rise) {
        v.setAlpha(0f);
        v.setTranslationY(rise);
        long delay = Math.min(index, 12) * STAGGER_MS;
        v.animate().alpha(1f).setStartDelay(delay).setDuration(ENTER_MS).start();
        SpringAnimation s = spring(v, DynamicAnimation.TRANSLATION_Y, 0f, SpringForce.STIFFNESS_LOW, 0.8f);
        v.postDelayed(s::start, delay);
    }

    /** قوائم: كل صف يدخل متتابعاً بانزلاق وتلاشٍ. */
    public static void listEntrance(RecyclerView list) {
        if (reduced(list.getContext())) {
            return;
        }
        LayoutAnimationController c = AnimationUtils.loadLayoutAnimation(list.getContext(), R.anim.list_enter);
        list.setLayoutAnimation(c);
        list.scheduleLayoutAnimation();
    }

    /** مؤشر شريط التبويب ينزلق بنابض إلى التبويب المحدد. */
    public static void slideIndicator(View indicator, View target) {
        int w = target.getWidth();
        if (w == 0) {
            target.post(() -> slideIndicator(indicator, target));
            return;
        }
        ViewGroup.LayoutParams lp = indicator.getLayoutParams();
        if (lp.width != w) {
            lp.width = w;
            indicator.setLayoutParams(lp);
        }
        float to = target.getLeft() - indicator.getLeft();
        if (reduced(indicator.getContext())) {
            indicator.setTranslationX(to);
            return;
        }
        spring(indicator, DynamicAnimation.TRANSLATION_X, to, SpringForce.STIFFNESS_MEDIUM, 0.7f).start();
    }

    private interface Visitor {
        void visit(View v);
    }

    private static void walk(View v, Visitor f) {
        f.visit(v);
        if (v instanceof RecyclerView) {
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), f);
            }
        }
    }
}
