package com.csm.mushafi;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.ColorUtils;

import com.csm.mushafi.view.AmbientDrawable;
import com.csm.mushafi.view.Motion;

/** أساس كل الشاشات: يطبّق ثيم التطبيق المختار (زمردي، ليلي، ياقوتي، كهرماني، لؤلؤي). */
public abstract class BaseActivity extends AppCompatActivity {

    private int appliedAppTheme;
    private AmbientDrawable ambient;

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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        appliedAppTheme = new ReadingPrefs(this).appTheme();
        setTheme(AppThemes.style(appliedAppTheme));
        super.onCreate(savedInstanceState);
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
        if (ambient != null) {
            ambient.start();
        }
        if (new ReadingPrefs(this).appTheme() != appliedAppTheme) {
            recreate();
        }
    }
}
