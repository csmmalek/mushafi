package com.csm.mushafi.stats;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DailyGoalTest {
    @Test
    public void clampKeepsGoalInRange() {
        assertEquals(1, DailyGoal.clamp(-3));
        assertEquals(1, DailyGoal.clamp(0));
        assertEquals(7, DailyGoal.clamp(7));
        assertEquals(604, DailyGoal.clamp(9000));
    }
}
