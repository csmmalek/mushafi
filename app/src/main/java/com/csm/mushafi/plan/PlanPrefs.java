package com.csm.mushafi.plan;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/** إعدادات ورد الختمة اليومي (محلية). */
public final class PlanPrefs {
    private final SharedPreferences p;

    public PlanPrefs(Context c) {
        p = c.getApplicationContext().getSharedPreferences("mushafi_plan", Context.MODE_PRIVATE);
    }

    public boolean active() {
        return p.contains("start");
    }

    public LocalDate start() {
        return LocalDate.ofEpochDay(p.getLong("start", 0));
    }

    public int days() {
        return p.getInt("days", 30);
    }

    public void begin(LocalDate start, int days) {
        p.edit().putLong("start", start.toEpochDay()).putInt("days", days).remove("done").apply();
    }

    public void stop() {
        p.edit().remove("start").remove("done").apply();
    }

    /** رقم اليوم في الخطة (1 = يوم البدء)، قد يكون ≤0 قبل البدء أو أكبر من المدة بعد الانتهاء. */
    public int dayIndex(LocalDate today) {
        return (int) (today.toEpochDay() - p.getLong("start", 0)) + 1;
    }

    public Set<String> done() {
        return new HashSet<>(p.getStringSet("done", new HashSet<>()));
    }

    public boolean isDone(int day) {
        return done().contains(Integer.toString(day));
    }

    public void setDone(int day, boolean on) {
        Set<String> s = done();
        if (on) {
            s.add(Integer.toString(day));
        } else {
            s.remove(Integer.toString(day));
        }
        p.edit().putStringSet("done", s).apply();
    }

    /** وقت التذكير اليومي بالدقائق من منتصف الليل، أو -1 إيقاف. */
    public int reminderMinutes() {
        return p.getInt("remind", -1);
    }

    public void setReminderMinutes(int m) {
        p.edit().putInt("remind", m).apply();
    }
}
