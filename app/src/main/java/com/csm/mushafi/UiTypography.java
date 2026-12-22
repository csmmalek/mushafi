package com.csm.mushafi;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.csm.mushafi.view.FitPageTextView;

/** Applies the user's Arabic UI font and size without touching Quran-script text. */
final class UiTypography {
    private static Typeface plexArabic;

    private UiTypography() {
    }

    static void applyTree(View root, Context context) {
        if (root == null) {
            return;
        }
        ReadingPrefs prefs = new ReadingPrefs(context);
        Typeface plex = prefs.uiFont() == 1 ? plexArabic(context) : null;
        float scale = prefs.uiTextPercent() / 100f;
        apply(root, scale, plex, prefs.uiFont());
    }

    private static Typeface plexArabic(Context context) {
        if (plexArabic == null) {
            try {
                plexArabic = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic);
            } catch (RuntimeException ignored) {
                // The platform's Arabic sans-serif remains a safe fallback.
            }
        }
        return plexArabic;
    }

    private static void apply(View view, float scale, Typeface plex, int fontChoice) {
        if (view instanceof FitPageTextView || isSkipped(view)) {
            return;
        }
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            Object sizeTag = text.getTag(R.id.ui_base_text_size);
            float baseSize = sizeTag instanceof Float ? (Float) sizeTag : text.getTextSize();
            if (!(sizeTag instanceof Float)) {
                text.setTag(R.id.ui_base_text_size, baseSize);
            }
            float targetSize = baseSize * scale;
            if (Math.abs(text.getTextSize() - targetSize) > 0.5f) {
                text.setTextSize(TypedValue.COMPLEX_UNIT_PX, targetSize);
            }

            Object typefaceTag = text.getTag(R.id.ui_base_typeface);
            Typeface baseTypeface = typefaceTag instanceof Typeface
                    ? (Typeface) typefaceTag : text.getTypeface();
            if (!(typefaceTag instanceof Typeface)) {
                text.setTag(R.id.ui_base_typeface, baseTypeface);
            }
            int style = baseTypeface == null ? Typeface.NORMAL : baseTypeface.getStyle();
            int appliedKey = (fontChoice << 4) | style;
            Object appliedTag = text.getTag(R.id.ui_applied_font);
            if (!(appliedTag instanceof Integer) || (Integer) appliedTag != appliedKey) {
                Typeface targetTypeface = fontChoice == 1 && plex != null
                        ? Typeface.create(plex, style) : baseTypeface;
                if (targetTypeface != null) {
                    text.setTypeface(targetTypeface);
                }
                text.setTag(R.id.ui_applied_font, appliedKey);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                apply(group.getChildAt(i), scale, plex, fontChoice);
            }
        }
    }

    private static boolean isSkipped(View view) {
        if (view.getTag(R.id.ui_typography_skip) != null) {
            return true;
        }
        Object plainTag = view.getTag();
        return "ui_typography_skip".equals(plainTag)
                || (plainTag instanceof Integer && (Integer) plainTag == R.id.ui_typography_skip);
    }
}
