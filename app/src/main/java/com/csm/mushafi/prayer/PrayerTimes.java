package com.csm.mushafi.prayer;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * حساب أوقات الصلاة محلياً دون إنترنت، بالمعادلات الفلكية المعروفة (موضع الشمس ومعادلة الزمن
 * وزاوية الفجر والعشاء وظل العصر). النتائج تقريبية بدقة دقائق، وتختلف بحسب طريقة الحساب المعتمدة
 * في بلدك، فيُنصح بمقارنتها بتقويم مسجد منطقتك.
 */
public final class PrayerTimes {

    public static final int FAJR = 0;
    public static final int SUNRISE = 1;
    public static final int DHUHR = 2;
    public static final int ASR = 3;
    public static final int MAGHRIB = 4;
    public static final int ISHA = 5;
    public static final int COUNT = 6;

    /** طرق الحساب: زاوية الفجر، وزاوية العشاء أو (إن كانت سالبة) دقائق بعد المغرب. */
    public enum Method {
        UMM_AL_QURA(18.5, -90),
        MWL(18, 17),
        EGYPT(19.5, 17.5),
        KARACHI(18, 18),
        ISNA(15, 15);

        final double fajr;
        final double isha;

        Method(double fajr, double isha) {
            this.fajr = fajr;
            this.isha = isha;
        }
    }

    private PrayerTimes() {
    }

    /**
     * @param asrFactor 1 للجمهور (ظل المثل)، 2 للحنفية (ظل المثلين)
     * @return وقت كل صلاة بالمللي ثانية (epoch)، أو null لصلاة لا تُحسب في هذا العرض/التاريخ
     */
    public static long[] compute(int year, int month, int day, double lat, double lon,
                                 TimeZone tz, Method method, int asrFactor) {
        Calendar cal = Calendar.getInstance(tz);
        cal.clear();
        cal.set(year, month - 1, day, 0, 0, 0);
        long base = cal.getTimeInMillis();
        double tzHours = tz.getOffset(base + 12L * 3_600_000L) / 3_600_000.0;

        double jd = julian(year, month, day) - lon / (15.0 * 24.0);
        double[] t = {5, 6, 12, 13, 18, 18};
        double[] r = new double[COUNT];
        for (int iter = 0; iter < 2; iter++) {
            double[] day01 = new double[COUNT];
            for (int i = 0; i < COUNT; i++) {
                day01[i] = t[i] / 24.0;
            }
            double dhuhr = midDay(jd + day01[DHUHR]) + tzHours - lon / 15.0;
            r[DHUHR] = dhuhr;
            r[FAJR] = dhuhr - angleTime(method.fajr, jd + day01[FAJR], lat);
            r[SUNRISE] = dhuhr - angleTime(0.833, jd + day01[SUNRISE], lat);
            r[ASR] = dhuhr + asrTime(asrFactor, jd + day01[ASR], lat);
            r[MAGHRIB] = dhuhr + angleTime(0.833, jd + day01[MAGHRIB], lat);
            r[ISHA] = method.isha < 0
                    ? r[MAGHRIB] + (-method.isha) / 60.0
                    : dhuhr + angleTime(method.isha, jd + day01[ISHA], lat);
            for (int i = 0; i < COUNT; i++) {
                t[i] = r[i];
            }
        }
        // عروض عالية: إن تعذّر حساب الفجر/العشاء بالزاوية نستعمل جزءاً من الليل (طريقة الزاوية/60)
        double night = fix24(r[SUNRISE] - r[MAGHRIB]);
        if (Double.isNaN(r[FAJR])) {
            r[FAJR] = r[SUNRISE] - method.fajr / 60.0 * night;
        }
        if (Double.isNaN(r[ISHA]) && method.isha > 0) {
            r[ISHA] = r[MAGHRIB] + method.isha / 60.0 * night;
        }
        long[] out = new long[COUNT];
        for (int i = 0; i < COUNT; i++) {
            if (Double.isNaN(r[i])) {
                return null;
            }
            out[i] = base + Math.round(fix24(r[i]) * 3_600_000.0);
        }
        // الأوقات ترتَّب لتكون تصاعدية في اليوم نفسه
        return out;
    }

    // ---- فلك ----

    private static double julian(int y, int m, int d) {
        if (m <= 2) {
            y -= 1;
            m += 12;
        }
        double a = Math.floor(y / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + b - 1524.5;
    }

    private static double[] sunPosition(double jd) {
        double dd = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * dd);
        double q = fixAngle(280.459 + 0.98564736 * dd);
        double l = fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g));
        double e = 23.439 - 0.00000036 * dd;
        double ra = Math.toDegrees(Math.atan2(cos(e) * sin(l), cos(l))) / 15.0;
        double eqt = q / 15.0 - fix24(ra);
        double decl = Math.toDegrees(Math.asin(sin(e) * sin(l)));
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd) {
        return fix24(12 - sunPosition(jd)[1]);
    }

    /** الساعات من الظهر حتى تبلغ الشمس زاوية انخفاض معيّنة تحت الأفق. */
    private static double angleTime(double angle, double jd, double lat) {
        double decl = sunPosition(jd)[0];
        double v = (-sin(angle) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat));
        if (v < -1 || v > 1) {
            return Double.NaN;
        }
        return Math.toDegrees(Math.acos(v)) / 15.0;
    }

    private static double asrTime(int factor, double jd, double lat) {
        double decl = sunPosition(jd)[0];
        double angle = -Math.toDegrees(Math.atan(1.0 / (factor + Math.tan(Math.toRadians(Math.abs(lat - decl))))));
        return angleTime(angle, jd, lat);
    }

    private static double sin(double d) {
        return Math.sin(Math.toRadians(d));
    }

    private static double cos(double d) {
        return Math.cos(Math.toRadians(d));
    }

    private static double fixAngle(double a) {
        a = a - 360.0 * Math.floor(a / 360.0);
        return a < 0 ? a + 360.0 : a;
    }

    private static double fix24(double h) {
        h = h - 24.0 * Math.floor(h / 24.0);
        return h < 0 ? h + 24.0 : h;
    }
}
