package com.csm.mushafi;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ScrollView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.ColorUtils;

import com.csm.mushafi.view.AmbientDrawable;
import com.csm.mushafi.view.Motion;

/** أساس كل الشاشات: يطبّق ثيم التطبيق المختار (زمردي، ليلي، ياقوتي، كهرماني، لؤلؤي). */
public abstract class BaseActivity extends AppCompatActivity {

    private int appliedAppTheme;
    private int appliedUiFont;
    private int appliedUiTextPercent;
    private int appliedQuranFont;
    private int appliedQuranLineSpacing;
    private int appliedPageTheme;
    private boolean appliedReduceMotion;
    private AmbientDrawable ambient;
    private ViewTreeObserver typographyObserver;
    private ViewTreeObserver.OnGlobalLayoutListener typographyListener;

    /** الشاشات ذات الخلفية الخاصة (المصحف) تعيد false. */
    protected boolean useAmbientBackground() {
        return true;
    }

    private int themeColor(int attr) {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(attr, tv, true);
        return tv.data;
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        ViewGroup content = findViewById(android.R.id.content);
        View root = content.getChildAt(0);
        if (root == null) {
            return;
        }
        View backButton = root.findViewById(R.id.btn_back);
        if (backButton instanceof android.widget.Button) {
            UiAssets.setStartIcon(this, (android.widget.Button) backButton, R.drawable.ui_icon_back, 18);
        }
        applyResponsiveWidth(root);
        UiTypography.applyTree(root, this);
        removeTypographyListener();
        typographyObserver = root.getViewTreeObserver();
        typographyListener = () -> UiTypography.applyTree(root, BaseActivity.this);
        typographyObserver.addOnGlobalLayoutListener(typographyListener);
        if (useAmbientBackground() && !Motion.reduced(this)) {
            TypedValue tv = new TypedValue();
            getTheme().resolveAttribute(R.attr.appBackground, tv, true);
            Drawable base = tv.resourceId != 0 ? AppCompatResources.getDrawable(this, tv.resourceId) : null;
            if (base != null) {
                ambient = new AmbientDrawable(base,
                        ColorUtils.setAlphaComponent(themeColor(R.attr.accent), 0x30),
                        ColorUtils.setAlphaComponent(themeColor(R.attr.textMuted), 0x26));
                if (appliedAppTheme == AppThemes.RAMADAN) {
                    ambient.withStars(ColorUtils.setAlphaComponent(themeColor(R.attr.accentSoft), 0xE0),
                            getResources().getDisplayMetrics().density);
                }
                getWindow().setBackgroundDrawable(ambient);
                root.setBackground(null);
            }
        }
        root.post(() -> {
            Motion.attachPress(root);
            Motion.reveal(root);
        });
    }

    private void applyResponsiveWidth(View view) {
        int widthDp = getResources().getConfiguration().screenWidthDp;
        if (widthDp < 600 || !(view instanceof ViewGroup)) {
            return;
        }
        if (view instanceof ScrollView) {
            ScrollView scroll = (ScrollView) view;
            if (scroll.getChildCount() > 0) {
                View child = scroll.getChildAt(0);
                ViewGroup.LayoutParams lp = child.getLayoutParams();
                if (lp != null && lp.width == ViewGroup.LayoutParams.MATCH_PARENT
                        && lp instanceof FrameLayout.LayoutParams) {
                    int maxWidthDp = widthDp >= 1000 ? 920 : 820;
                    lp.width = Math.round(Math.min(widthDp - 64, maxWidthDp)
                            * getResources().getDisplayMetrics().density);
                    ((FrameLayout.LayoutParams) lp).gravity = Gravity.CENTER_HORIZONTAL;
                    child.setLayoutParams(lp);
                }
            }
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            applyResponsiveWidth(group.getChildAt(i));
        }
    }

    private void removeTypographyListener() {
        if (typographyObserver != null && typographyListener != null && typographyObserver.isAlive()) {
            typographyObserver.removeOnGlobalLayoutListener(typographyListener);
        }
        typographyObserver = null;
        typographyListener = null;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        ReadingPrefs prefs = new ReadingPrefs(this);
        appliedAppTheme = prefs.appTheme();
        appliedUiFont = prefs.uiFont();
        appliedUiTextPercent = prefs.uiTextPercent();
        appliedQuranFont = prefs.fontSp();
        appliedQuranLineSpacing = prefs.quranLineSpacingPercent();
        appliedPageTheme = prefs.pageTheme();
        appliedReduceMotion = prefs.reduceMotion();
        setTheme(AppThemes.style(appliedAppTheme));
        super.onCreate(savedInstanceState);
        if (Motion.reduced(this)) {
            getTheme().applyStyle(R.style.MushafiReduceMotion, true);
        }
        applyMotionWindowAnimations();
    }

    private void applyMotionWindowAnimations() {
        getWindow().setWindowAnimations(Motion.reduced(this)
                ? R.style.Mushafi_WindowAnim_None : R.style.Mushafi_WindowAnim);
    }

    @Override
    protected void onPause() {
        if (ambient != null) {
            ambient.stop();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ambient != null && !Motion.reduced(this)) {
            ambient.start();
        }
        ReadingPrefs prefs = new ReadingPrefs(this);
        if (prefs.appTheme() != appliedAppTheme
                || prefs.uiFont() != appliedUiFont
                || prefs.uiTextPercent() != appliedUiTextPercent
                || prefs.fontSp() != appliedQuranFont
                || prefs.quranLineSpacingPercent() != appliedQuranLineSpacing
                || prefs.pageTheme() != appliedPageTheme
                || prefs.reduceMotion() != appliedReduceMotion) {
            if (prefs.reduceMotion() != appliedReduceMotion) {
                if (ambient != null) {
                    ambient.stop();
                    ambient = null;
                }
                getWindow().setWindowAnimations(0);
            }
            recreate();
        }
    }

    @Override
    protected void onDestroy() {
        removeTypographyListener();
        super.onDestroy();
    }
}
