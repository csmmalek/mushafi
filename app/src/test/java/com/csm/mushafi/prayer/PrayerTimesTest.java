package com.csm.mushafi.prayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

public class PrayerTimesTest {

    /** دقيقة من منتصف الليل بتوقيت المنطقة. */
    private static double minutes(long millis, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(millis);
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE) + c.get(Calendar.SECOND) / 60.0;
    }

    private static double hm(int h, int m) {
        return h * 60 + m;
    }

    private static void near(String what, double expected, double actual, double tol) {
        assertEquals(what, expected, actual, tol);
    }

    // القيم المرجعية من حساب فلكي مستقل (مكتبة astral): شروق/غروب/زوال، وفجر وعشاء بزوايا معلومة.

    @Test
    public void adenDecember() {
        TimeZone tz = TimeZone.getTimeZone("Asia/Aden");
        long[] t = PrayerTimes.compute(2026, 12, 1, 12.7855, 45.0187, tz, PrayerTimes.Method.UMM_AL_QURA, 1);
        assertNotNull(t);
        near("fajr", hm(4, 48) + 0.5, minutes(t[PrayerTimes.FAJR], tz), 2);
        near("sunrise", hm(6, 6), minutes(t[PrayerTimes.SUNRISE], tz), 2);
        near("dhuhr", hm(11, 48) + 0.75, minutes(t[PrayerTimes.DHUHR], tz), 2);
        near("maghrib", hm(17, 31) + 0.5, minutes(t[PrayerTimes.MAGHRIB], tz), 2);
        near("isha = maghrib + 90", minutes(t[PrayerTimes.MAGHRIB], tz) + 90, minutes(t[PrayerTimes.ISHA], tz), 0.01);
        near("asr", hm(15, 5) + 0.8, minutes(t[PrayerTimes.ASR], tz), 2);
    }

    @Test
    public void makkahJune() {
        TimeZone tz = TimeZone.getTimeZone("Asia/Riyadh");
        long[] t = PrayerTimes.compute(2026, 6, 21, 21.4225, 39.8262, tz, PrayerTimes.Method.UMM_AL_QURA, 1);
        assertNotNull(t);
        near("fajr", hm(4, 11), minutes(t[PrayerTimes.FAJR], tz), 2);
        near("sunrise", hm(5, 39) + 0.5, minutes(t[PrayerTimes.SUNRISE], tz), 2);
        near("dhuhr", hm(12, 22) + 0.4, minutes(t[PrayerTimes.DHUHR], tz), 2);
        near("maghrib", hm(19, 5) + 0.5, minutes(t[PrayerTimes.MAGHRIB], tz), 2);
    }

    @Test
    public void cairoMarchWithAngleBasedIsha() {
        TimeZone tz = TimeZone.getTimeZone("Africa/Cairo");
        long[] t = PrayerTimes.compute(2026, 3, 20, 30.0444, 31.2357, tz, PrayerTimes.Method.MWL, 1);
        assertNotNull(t);
        near("fajr 18", hm(4, 39) + 0.3, minutes(t[PrayerTimes.FAJR], tz), 2);
        near("sunrise", hm(5, 59) + 0.3, minutes(t[PrayerTimes.SUNRISE], tz), 2);
        near("isha 17", hm(19, 21) + 0.5, minutes(t[PrayerTimes.ISHA], tz), 2);
    }

    @Test
    public void londonWinterIsOrdered() {
        TimeZone tz = TimeZone.getTimeZone("Europe/London");
        long[] t = PrayerTimes.compute(2026, 12, 21, 51.5072, -0.1276, tz, PrayerTimes.Method.MWL, 1);
        assertNotNull(t);
        for (int i = 1; i < PrayerTimes.COUNT; i++) {
            assertTrue("prayer " + i + " after " + (i - 1), t[i] > t[i - 1]);
        }
        near("sunrise", hm(8, 4), minutes(t[PrayerTimes.SUNRISE], tz), 2);
    }

    @Test
    public void hanafiAsrIsLaterThanShafii() {
        TimeZone tz = TimeZone.getTimeZone("Asia/Aden");
        long[] s = PrayerTimes.compute(2026, 12, 1, 12.7855, 45.0187, tz, PrayerTimes.Method.UMM_AL_QURA, 1);
        long[] h = PrayerTimes.compute(2026, 12, 1, 12.7855, 45.0187, tz, PrayerTimes.Method.UMM_AL_QURA, 2);
        assertTrue(h[PrayerTimes.ASR] > s[PrayerTimes.ASR]);
    }
}
