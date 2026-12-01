package com.csm.mushafi;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.csm.mushafi.calendar.HijriCalendar;
import com.csm.mushafi.plan.RamadanPlan;
import com.csm.mushafi.qibla.QiblaMath;

import org.junit.Test;

import java.time.LocalDate;

public class CalendarQiblaPlanTest {
    @Test
    public void qiblaBearingsMatchKnownValues() {
        assertEquals(119.0, QiblaMath.bearing(51.5074, -0.1278), 1.0);    // لندن
        assertEquals(58.5, QiblaMath.bearing(40.7128, -74.0060), 1.0);    // نيويورك
        assertEquals(136.2, QiblaMath.bearing(30.0444, 31.2357), 1.0);    // القاهرة
        double aden = QiblaMath.bearing(12.78, 45.04);
        assertTrue(aden > 320 && aden < 345);
    }

    @Test
    public void deltaIsShortestSignedAngle() {
        assertEquals(20, QiblaMath.delta(350, 10), 1e-9);
        assertEquals(-20, QiblaMath.delta(10, 350), 1e-9);
        assertEquals(0, QiblaMath.delta(120, 120), 1e-9);
    }

    @Test
    public void hijriConversionRoundTrips() {
        LocalDate d = LocalDate.of(2026, 2, 19);
        assertEquals(1447, HijriCalendar.year(d));
        assertTrue(HijriCalendar.month(d) == 8 || HijriCalendar.month(d) == 9);
        assertTrue(HijriCalendar.daysUntil(LocalDate.of(2026, 1, 1), HijriCalendar.RAMADAN, 1) > 30);
    }

    @Test
    public void ramadanPlanCoversAllPagesWithoutGaps() {
        int[] juz = new int[30];
        for (int i = 0; i < 30; i++) {
            juz[i] = 1 + i * 20 + (i > 0 ? 1 : 0);
        }
        int next = 1;
        for (int d = 1; d <= 30; d++) {
            int[] r = RamadanPlan.pagesForDay(30, d, juz);
            assertEquals(next, r[0]);
            next = r[1] + 1;
        }
        assertEquals(605, next);
        next = 1;
        for (int d = 1; d <= 15; d++) {
            int[] r = RamadanPlan.pagesForDay(15, d, null);
            if (r == null) {
                break;
            }
            assertEquals(next, r[0]);
            next = r[1] + 1;
        }
        assertEquals(605, next);
        assertNull(RamadanPlan.pagesForDay(30, 31, juz));
        assertArrayEquals(new int[]{1, 21}, RamadanPlan.pagesForDay(30, 1, null));
    }
}
