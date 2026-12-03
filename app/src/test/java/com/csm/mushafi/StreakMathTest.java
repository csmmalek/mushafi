package com.csm.mushafi;

import static org.junit.Assert.assertEquals;

import com.csm.mushafi.stats.StreakMath;

import org.junit.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

public class StreakMathTest {
    private static final LocalDate T = LocalDate.of(2026, 12, 10);

    private static Set<LocalDate> days(int... offsets) {
        Set<LocalDate> s = new HashSet<>();
        for (int o : offsets) {
            s.add(T.minusDays(o));
        }
        return s;
    }

    @Test
    public void currentStreakCountsBackFromToday() {
        assertEquals(3, StreakMath.current(days(0, 1, 2, 4), T));
    }

    @Test
    public void streakSurvivesUntilEndOfDayIfYesterdayRead() {
        assertEquals(2, StreakMath.current(days(1, 2), T));
    }

    @Test
    public void streakBreaksAfterMissedDay() {
        assertEquals(0, StreakMath.current(days(2, 3), T));
    }

    @Test
    public void bestStreakFindsLongestRun() {
        assertEquals(4, StreakMath.best(days(0, 1, 5, 6, 7, 8, 12)));
        assertEquals(0, StreakMath.best(days()));
    }
}
