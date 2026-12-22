package com.csm.mushafi.view;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.content.res.AppCompatResources;

import com.csm.mushafi.R;

/** Accessible, functional settings switch using the supplied transparent sprite states. */
public final class UiSpriteSwitch extends LinearLayout {

    public interface OnCheckedChangeListener {
        void onCheckedChanged(UiSpriteSwitch view, boolean checked);
    }

    private final TextView label;
    private final ImageView sprite;
    private boolean checked;
    private OnCheckedChangeListener listener;

    public UiSpriteSwitch(Context context) {
        this(context, null);
    }

    public UiSpriteSwitch(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public UiSpriteSwitch(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setClickable(true);
        setFocusable(true);
        setPadding(dp(4), 0, dp(4), 0);
        setTag(R.id.motion_press, Boolean.TRUE);

        CharSequence text = null;
        ColorStateList textColor = null;
        float textSizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16,
                getResources().getDisplayMetrics());
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs,
                    new int[]{android.R.attr.text, android.R.attr.textColor, android.R.attr.textSize},
                    defStyleAttr, 0);
            text = a.getText(0);
            textColor = a.getColorStateList(1);
            textSizePx = a.getDimension(2, textSizePx);
            a.recycle();
        }

        label = new TextView(context);
        label.setText(text);
        if (textColor != null) {
            label.setTextColor(textColor);
        } else {
            TypedValue color = new TypedValue();
            context.getTheme().resolveAttribute(R.attr.textPrimary, color, true);
            label.setTextColor(color.data);
        }
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx);
        label.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(label, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));

        sprite = new ImageView(context);
        sprite.setScaleType(ImageView.ScaleType.FIT_CENTER);
        sprite.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        LayoutParams spriteParams = new LayoutParams(dp(64), dp(36));
        spriteParams.setMarginStart(dp(12));
        addView(sprite, spriteParams);

        setChecked(false);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    public boolean isChecked() {
        return checked;
    }

    /** Programmatic state changes do not invoke the listener, matching CompoundButton behavior. */
    public void setChecked(boolean checked) {
        if (this.checked == checked) {
            updateState();
            return;
        }
        this.checked = checked;
        updateState();
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        this.listener = listener;
    }

    private void toggle() {
        if (!isEnabled()) {
            return;
        }
        setChecked(!checked);
        if (listener != null) {
            listener.onCheckedChanged(this, checked);
        }
    }

    private void updateState() {
        sprite.setImageDrawable(AppCompatResources.getDrawable(getContext(), checked
                ? R.drawable.ui_control_switch_on : R.drawable.ui_control_switch_off));
        setSelected(checked);
        CharSequence title = label.getText();
        setContentDescription(title == null ? null : title + ", " + getResources().getString(
                checked ? R.string.accessibility_enabled : R.string.accessibility_disabled));
        invalidate();
    }

    @Override
    public boolean performClick() {
        if (!isEnabled()) {
            return false;
        }
        toggle();
        super.performClick();
        return true;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (label != null) {
            label.setEnabled(enabled);
        }
        if (sprite != null) {
            sprite.setAlpha(enabled ? 1f : 0.5f);
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(android.widget.CompoundButton.class.getName());
        info.setCheckable(true);
        info.setChecked(checked);
        info.setClickable(isEnabled());
    }
}
