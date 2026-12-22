package com.csm.mushafi;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.stats.ReadingStats;
import com.csm.mushafi.stats.StreakMath;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Set;

/** سلسلة القراءة وإحصاءات الصفحات. */
public class StatsActivity extends BaseActivity {
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        body = findViewById(R.id.stats_body);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private int attr(int a) {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(a, tv, true);
        return tv.data;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView text(String s, int sp, int color, boolean bold, int gravity) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(gravity);
        if (bold) {
            t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return t;
    }

    private LinearLayout card(String big, String label, int primary, int muted, int accent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setBackgroundResource(R.drawable.bg_feature_card);
        c.setPadding(dp(8), dp(14), dp(8), dp(14));
        c.addView(text(big, 30, accent, true, Gravity.CENTER));
        c.addView(text(label, 13, muted, false, Gravity.CENTER));
        return c;
    }

    private LinearLayout achievementBadge(int days, int icon, int best, int muted, int accent) {
        LinearLayout badge = new LinearLayout(this);
        badge.setOrientation(LinearLayout.VERTICAL);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.bg_feature_card);
        badge.setPadding(dp(6), dp(10), dp(6), dp(10));

        ImageView artwork = new ImageView(this);
        artwork.setImageResource(icon);
        artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artwork.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        badge.addView(artwork, new LinearLayout.LayoutParams(dp(58), dp(58)));
        badge.addView(text(ArabicDigits.format(days), 20, accent, true, Gravity.CENTER));
        badge.addView(text(getString(R.string.stats_badge_days), 11, muted, false, Gravity.CENTER));
        badge.setAlpha(best >= days ? 1f : 0.32f);
        return badge;
    }

    private void render() {
        body.removeAllViews();
        int primary = attr(R.attr.textPrimary);
        int muted = attr(R.attr.textMuted);
        int accent = attr(R.attr.accent);
        ReadingStats stats = new ReadingStats(this);
        LocalDate today = LocalDate.now();
        Set<LocalDate> days = stats.days();

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        addCard(row1, card(ArabicDigits.format(StreakMath.current(days, today)),
                getString(R.string.stats_streak), primary, muted, accent));
        addCard(row1, card(ArabicDigits.format(StreakMath.best(days)),
                getString(R.string.stats_best), primary, muted, accent));
        body.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        addCard(row2, card(ArabicDigits.format(stats.pagesOn(today)),
                getString(R.string.stats_today), primary, muted, accent));
        addCard(row2, card(ArabicDigits.format(stats.pagesInLastDays(7, today)),
                getString(R.string.stats_week), primary, muted, accent));
        addCard(row2, card(ArabicDigits.format(stats.totalPages()),
                getString(R.string.stats_total), primary, muted, accent));
        body.addView(row2);

        ImageView divider = new ImageView(this);
        divider.setImageResource(R.drawable.ui_ornament_divider);
        divider.setScaleType(ImageView.ScaleType.FIT_CENTER);
        divider.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams dividerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        dividerLp.topMargin = dp(8);
        body.addView(divider, dividerLp);

        TextView badgesTitle = text(getString(R.string.stats_badges), 15, accent, true, Gravity.START);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(22);
        badgesTitle.setLayoutParams(blp);
        body.addView(badgesTitle);
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        int best = StreakMath.best(days);
        int[] milestones = {7, 30, 100};
        int[] badgeArt = {R.drawable.ui_badge_crown, R.drawable.ui_badge_medal, R.drawable.ui_badge_star};
        for (int i = 0; i < milestones.length; i++) {
            addCard(row3, achievementBadge(milestones[i], badgeArt[i], best, muted, accent));
        }
        body.addView(row3);

        TextView chartTitle = text(getString(R.string.stats_chart), 15, accent, true, Gravity.START);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(22);
        chartTitle.setLayoutParams(tlp);
        body.addView(chartTitle);

        int max = 1;
        for (int i = 0; i < 7; i++) {
            max = Math.max(max, stats.pagesOn(today.minusDays(i)));
        }
        LinearLayout chart = new LinearLayout(this);
        chart.setOrientation(LinearLayout.HORIZONTAL);
        chart.setGravity(Gravity.BOTTOM);
        chart.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(150));
        clp.topMargin = dp(10);
        chart.setLayoutParams(clp);
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            int n = stats.pagesOn(d);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            colLp.setMargins(dp(3), 0, dp(3), 0);
            col.setLayoutParams(colLp);
            col.addView(text(n > 0 ? ArabicDigits.format(n) : "", 11, muted, false, Gravity.CENTER));
            android.view.View bar = new android.view.View(this);
            bar.setBackgroundColor(n > 0 ? accent : muted);
            bar.setAlpha(n > 0 ? 1f : 0.25f);
            int h = n > 0 ? Math.max(dp(6), dp(90) * n / max) : dp(4);
            col.addView(bar, new LinearLayout.LayoutParams(dp(22), h));
            col.addView(text(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, new Locale("ar")), 11, muted, false, Gravity.CENTER));
            chart.addView(col);
        }
        body.addView(chart);
        TextView note = text(getString(R.string.stats_note), 11, muted, false, Gravity.START);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(16);
        note.setLayoutParams(nlp);
        body.addView(note);
    }

    private void addCard(LinearLayout row, LinearLayout card) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        row.addView(card, lp);
    }
}
