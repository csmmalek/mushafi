package com.csm.mushafi.calendar;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;

/** التاريخ الهجري (أم القرى) وحساب الأيام المتبقية للمناسبات. قد يختلف يوماً عن الرؤية المحلية. */
public final class HijriCalendar {
    public static final int RAMADAN = 9;
    public static final int SHAWWAL = 10;
    public static final int DHUL_HIJJAH = 12;

    private static final String[] MONTHS = {"محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};

    private HijriCalendar() {
    }

    public static int year(LocalDate d) {
        return HijrahDate.from(d).get(ChronoField.YEAR);
    }

    public static int month(LocalDate d) {
        return HijrahDate.from(d).get(ChronoField.MONTH_OF_YEAR);
    }

    public static int day(LocalDate d) {
        return HijrahDate.from(d).get(ChronoField.DAY_OF_MONTH);
    }

    public static String monthName(int month) {
        return MONTHS[Math.max(1, Math.min(12, month)) - 1];
    }

    /** الأيام من اليوم حتى أول حدوث قادم (أو اليوم نفسه = 0) لشهر ويوم هجريين. */
    public static long daysUntil(LocalDate today, int month, int day) {
        int y = year(today);
        for (int add = 0; add < 3; add++) {
            LocalDate target = HijrahDate.of(y + add, month, day).query(java.time.temporal.TemporalQueries.localDate());
            if (!target.isBefore(today)) {
                return ChronoUnit.DAYS.between(today, target);
            }
        }
        return -1;
    }

    /** يوم رمضان (1–30) إن كنا في رمضان، وإلا 0. */
    public static int ramadanDay(LocalDate today) {
        return month(today) == RAMADAN ? day(today) : 0;
    }

    public static boolean isWhiteDay(LocalDate d) {
        int day = day(d);
        return day >= 13 && day <= 15 && month(d) != RAMADAN;
    }

    /** الاثنين والخميس. */
    public static boolean isMondayOrThursday(LocalDate d) {
        int w = d.getDayOfWeek().getValue();
        return w == 1 || w == 4;
    }
}
