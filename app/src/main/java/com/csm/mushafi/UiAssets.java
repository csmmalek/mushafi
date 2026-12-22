package com.csm.mushafi;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.widget.Button;
import android.widget.ImageView;

import androidx.appcompat.content.res.AppCompatResources;

/** Size-bounds supplied 3D PNG icons when used as compound drawables. */
final class UiAssets {

    private UiAssets() {
    }

    static void setTopIcon(Context context, Button button, int drawableId, float sizeDp) {
        Drawable icon = bounded(context, drawableId, sizeDp);
        button.setCompoundDrawables(null, icon, null, null);
    }

    static void setStartIcon(Context context, Button button, int drawableId, float sizeDp) {
        Drawable icon = bounded(context, drawableId, sizeDp);
        button.setCompoundDrawablesRelative(icon, null, null, null);
    }

    static void setImage(ImageView view, int drawableId) {
        view.setImageResource(drawableId);
    }

    private static Drawable bounded(Context context, int drawableId, float sizeDp) {
        Drawable icon = AppCompatResources.getDrawable(context, drawableId);
        if (icon == null) {
            return null;
        }
        int pixels = Math.round(sizeDp * context.getResources().getDisplayMetrics().density);
        icon = icon.mutate();
        icon.setBounds(0, 0, pixels, pixels);
        return icon;
    }
}
