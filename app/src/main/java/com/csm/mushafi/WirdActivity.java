package com.csm.mushafi;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.csm.mushafi.calendar.HijriCalendar;
import com.csm.mushafi.plan.PlanPrefs;
import com.csm.mushafi.prayer.PrayerScheduler;
import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.view.Motion;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** التقويم الهجري وورد الختمة اليومي بتذكير. */
public class WirdActivity extends BaseActivity {
    private static final int[] DAY_CHOICES = {30, 20, 15, 10};
    private PlanPrefs plan;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wird);
        plan = new PlanPrefs(this);
        body = findViewById(R.id.wird_body);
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

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private Button chip(String s, android.view.View.OnClickListener l) {
        Button b = new Button(this, null, 0, R.style.ChipButton);
        b.setText(s);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private String hijriString(LocalDate d) {
        return ArabicDigits.format(HijriCalendar.day(d)) + " " + HijriCalendar.monthName(HijriCalendar.month(d))
                + " " + ArabicDigits.format(HijriCalendar.year(d)) + " هـ";
    }

    private void render() {
        body.removeAllViews();
        int primary = attr(R.attr.textPrimary);
        int muted = attr(R.attr.textMuted);
        int accent = attr(R.attr.accent);
        LocalDate today = LocalDate.now();

        body.addView(text(hijriString(today), 26, accent, true));
        body.addView(text(today.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", new Locale("ar"))), 14, muted, false));

        int rd = HijriCalendar.ramadanDay(today);
        if (rd > 0) {
            body.addView(text(getString(R.string.cal_ramadan_day, ArabicDigits.format(rd)), 18, primary, true));
        } else {
            body.addView(text(getString(R.string.cal_until_ramadan,
                    ArabicDigits.format(HijriCalendar.daysUntil(today, HijriCalendar.RAMADAN, 1))), 18, primary, true));
        }
        body.addView(text(getString(R.string.cal_until_fitr,
                ArabicDigits.format(HijriCalendar.daysUntil(today, HijriCalendar.SHAWWAL, 1))), 15, primary, false));
        body.addView(text(getString(R.string.cal_until_adha,
                ArabicDigits.format(HijriCalendar.daysUntil(today, HijriCalendar.DHUL_HIJJAH, 10))), 15, primary, false));
        if (HijriCalendar.isWhiteDay(today)) {
            body.addView(text(getString(R.string.cal_white_day), 14, accent, false));
        } else if (HijriCalendar.isMondayOrThursday(today)) {
            body.addView(text(getString(R.string.cal_mon_thu), 14, accent, false));
        }
        body.addView(text(getString(R.string.cal_note), 11, muted, false));

        TextView h = text(getString(R.string.wird_title), 18, accent, true);
        ((LinearLayout.LayoutParams) h.getLayoutParams()).topMargin = dp(26);
        body.addView(h);

        if (!plan.active()) {
            body.addView(text(getString(R.string.wird_intro), 14, muted, false));
            body.addView(chip(getString(R.string.wird_start), v -> chooseDays()));
        } else {
            int day = plan.dayIndex(today);
            int days = plan.days();
            if (day < 1) {
                body.addView(text(getString(R.string.wird_starts_in, ArabicDigits.format(1 - day)), 16, primary, true));
            } else if (day > days) {
                body.addView(text(getString(R.string.wird_finished), 16, primary, true));
            } else {
                int[] pages = PrayerPlanHelper.pagesFor(this, days, day);
                if (pages != null) {
                    body.addView(text(getString(R.string.wird_today, ArabicDigits.format(day), ArabicDigits.format(days)), 16, primary, true));
                    body.addView(text(getString(R.string.wird_pages, ArabicDigits.format(pages[0]), ArabicDigits.format(pages[1])), 20, accent, true));
                    body.addView(chip(getString(R.string.wird_open), v -> startActivity(new Intent(this, PageReaderActivity.class)
                            .putExtra(PageReaderActivity.EXTRA_PAGE, pages[0]))));
                    boolean done = plan.isDone(day);
                    body.addView(chip(getString(done ? R.string.wird_undo : R.string.wird_done), v -> {
                        plan.setDone(day, !done);
                        render();
                    }));
                }
            }
            body.addView(text(getString(R.string.wird_progress, ArabicDigits.format(plan.done().size()), ArabicDigits.format(days)), 13, muted, false));
            int m = plan.reminderMinutes();
            String when = m < 0 ? getString(R.string.prayer_off)
                    : ArabicDigits.format(m / 60) + ":" + (m % 60 < 10 ? "٠" : "") + ArabicDigits.format(m % 60);
            body.addView(chip(getString(R.string.wird_reminder, when), v -> pickTime()));
            body.addView(chip(getString(R.string.wird_stop), v -> {
                plan.stop();
                PrayerScheduler.scheduleWird(this);
                render();
            }));
        }
        Motion.attachPress(body);
    }

    private void chooseDays() {
        String[] labels = new String[DAY_CHOICES.length];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = getString(R.string.wird_days_format, ArabicDigits.format(DAY_CHOICES[i]));
        }
        new AlertDialog.Builder(this).setTitle(R.string.wird_choose_days).setItems(labels, (d, w) -> chooseStart(DAY_CHOICES[w])).show();
    }

    private void chooseStart(int days) {
        LocalDate today = LocalDate.now();
        long untilRamadan = HijriCalendar.daysUntil(today, HijriCalendar.RAMADAN, 1);
        if (HijriCalendar.ramadanDay(today) > 0 || untilRamadan > 90 || untilRamadan <= 0) {
            begin(today, days);
            return;
        }
        String[] opts = {getString(R.string.wird_start_today),
                getString(R.string.wird_start_ramadan, ArabicDigits.format(untilRamadan))};
        new AlertDialog.Builder(this).setItems(opts, (d, w) -> begin(w == 0 ? today : today.plusDays(untilRamadan), days)).show();
    }

    private void begin(LocalDate start, int days) {
        plan.begin(start, days);
        if (plan.reminderMinutes() < 0) {
            plan.setReminderMinutes(20 * 60);
        }
        PrayerScheduler.scheduleWird(this);
        render();
    }

    private void pickTime() {
        int m = Math.max(0, plan.reminderMinutes());
        new TimePickerDialog(this, (v, h, mi) -> {
            plan.setReminderMinutes(h * 60 + mi);
            PrayerScheduler.scheduleWird(this);
            render();
        }, m / 60, m % 60, false).show();
    }
}
