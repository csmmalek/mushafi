package com.csm.mushafi;

import static org.junit.Assert.assertEquals;

import com.csm.mushafi.status.StatusScheduler;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public class StatusSchedulerTest {
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private static long at(int y, int mo, int d, int h, int mi, int s) {
        Calendar c = Calendar.getInstance(UTC);
        c.clear();
        c.set(y, mo, d, h, mi, s);
        return c.getTimeInMillis();
    }

    @Test
    public void beforeTimeWaitsUntilToday() {
        long now = at(2026, Calendar.DECEMBER, 10, 7, 0, 0);
        assertEquals(TimeUnit.HOURS.toMillis(1), StatusScheduler.delayMillis(now, 8 * 60, UTC));
    }

    @Test
    public void exactlyAtTimeWaitsUntilTomorrow() {
        long now = at(2026, Calendar.DECEMBER, 10, 8, 0, 0);
        assertEquals(TimeUnit.HOURS.toMillis(24), StatusScheduler.delayMillis(now, 8 * 60, UTC));
    }

    @Test
    public void afterTimeWaitsUntilTomorrow() {
        long now = at(2026, Calendar.DECEMBER, 10, 9, 0, 0);
        assertEquals(TimeUnit.HOURS.toMillis(23), StatusScheduler.delayMillis(now, 8 * 60, UTC));
    }

    @Test
    public void midnightAndLastMinuteWork() {
        long now = at(2026, Calendar.DECEMBER, 31, 23, 30, 0);
        assertEquals(TimeUnit.MINUTES.toMillis(30), StatusScheduler.delayMillis(now, 0, UTC));
        assertEquals(TimeUnit.MINUTES.toMillis(29), StatusScheduler.delayMillis(now, 23 * 60 + 59, UTC));
    }

    @Test
    public void delayIsAlwaysPositiveAndAtMostOneDay() {
        long now = at(2026, Calendar.MARCH, 15, 13, 37, 21);
        for (int m = 0; m < 1440; m += 7) {
            long d = StatusScheduler.delayMillis(now, m, UTC);
            assertEquals(true, d > 0 && d <= TimeUnit.DAYS.toMillis(1));
        }
    }
}
