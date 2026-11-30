package com.csm.mushafi.quran;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.csm.mushafi.quran.ReviewScheduler.Card;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class ReviewSchedulerTest {

    @Test
    public void firstRightAnswerSchedulesTomorrow() {
        Card c = ReviewScheduler.rate(null, 2, 255, true, 100);
        assertEquals(0, c.box);
        assertEquals(101, c.due);
        assertFalse(ReviewScheduler.isDue(c, 100));
        assertTrue(ReviewScheduler.isDue(c, 101));
    }

    @Test
    public void repeatedRightAnswersClimbBoxesAndStopAtTheLast() {
        Card c = null;
        long day = 0;
        for (int i = 0; i < 10; i++) {
            c = ReviewScheduler.rate(c, 1, 1, true, day);
            day = c.due;
        }
        assertEquals(ReviewScheduler.INTERVALS.length - 1, c.box);
        assertTrue(ReviewScheduler.isMastered(c));
    }

    @Test
    public void wrongAnswerResetsToFirstBoxAndIsDueToday() {
        Card good = new Card(3, 7, 4, 500);
        Card c = ReviewScheduler.rate(good, 3, 7, false, 200);
        assertEquals(0, c.box);
        assertEquals(200, c.due);
        assertTrue(ReviewScheduler.isDue(c, 200));
        assertFalse(ReviewScheduler.isMastered(c));
    }

    @Test
    public void encodeDecodeRoundTripAndSkipsCorruptEntries() {
        List<Card> in = Arrays.asList(new Card(1, 1, 0, 10), new Card(114, 6, 5, 99999));
        List<Card> out = ReviewScheduler.decode(ReviewScheduler.encode(in));
        assertEquals(2, out.size());
        assertEquals(114006, out.get(1).key());
        assertEquals(99999, out.get(1).due);
        List<Card> dirty = ReviewScheduler.decode("1:1:0:5;bad;0:1:0:5;2:300:0:5;2:3:9:5;;3:4:1:7");
        assertEquals(2, dirty.size());
        assertEquals(3004, dirty.get(1).key());
        assertTrue(ReviewScheduler.decode(null).isEmpty());
    }
}
