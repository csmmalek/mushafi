package com.csm.mushafi.quran;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AyahOfDayTest {
    @Test
    public void deterministicPerDay() {
        assertArrayEquals(AyahOfDay.forDay(100), AyahOfDay.forDay(100));
    }

    @Test
    public void cyclesThroughAllReferences() {
        int n = AyahOfDay.REFS.length;
        assertArrayEquals(AyahOfDay.forDay(1), AyahOfDay.forDay(1 + n));
        assertEquals(255, AyahOfDay.forDay(1)[1]);
    }

    @Test
    public void referencesAreValid() {
        for (int[] r : AyahOfDay.REFS) {
            assertTrue(r[0] >= 1 && r[0] <= 114 && r[1] >= 1);
        }
    }
}
