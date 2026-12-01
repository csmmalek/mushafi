package com.csm.mushafi.prayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DuaPickerTest {
    @Test
    public void durationClampedBetweenFiveAndTenSeconds() {
        assertEquals(5000, DuaPicker.durationMs("قصير"));
        assertEquals(10000, DuaPicker.durationMs(new String(new char[400]).replace('\0', 'ا')));
        long mid = DuaPicker.durationMs(new String(new char[60]).replace('\0', 'ا'));
        assertTrue(mid > 5000 && mid < 10000);
    }

    @Test
    public void filtersAyahsAndLongTexts() {
        assertFalse(DuaPicker.suitable("﴿ قل هو الله أحد ﴾ وما بعدها"));
        assertFalse(DuaPicker.suitable("قصير"));
        assertFalse(DuaPicker.suitable(new String(new char[300]).replace('\0', 'ا')));
        assertTrue(DuaPicker.suitable("اللهم اغفر لي ولوالدي"));
    }

    @Test
    public void cleanKeepsOnlyPureSupplications() {
        assertEquals("اللهم اغفر لي", DuaPicker.clean("((اللهم اغفر لي))"));
        assertNull(DuaPicker.clean("قال النبي: ((اللهم اغفر لي))"));
        assertNull(DuaPicker.clean("((أ)) و ((ب))"));
    }

    @Test
    public void extractsFromJson() throws Exception {
        String json = "[{\"id\":25,\"t\":\"x\",\"a\":[{\"x\":\"((اللهم صل على محمد وعلى آله))\",\"n\":\"\"}]},"
                + "{\"id\":1,\"t\":\"y\",\"a\":[{\"x\":\"((اللهم اغفر لي ذنبي كله))\",\"n\":\"\"},{\"x\":\"سرد بلا أقواس\",\"n\":\"\"}]}]";
        assertEquals(2, DuaPicker.extractSuitable(json).size());
        assertEquals("اللهم صل على محمد وعلى آله", DuaPicker.extractSalawat(json));
    }

    @Test
    public void quietHoursPushToMorning() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(2026, 5, 10, 23, 30, 0);
        long t = PrayerScheduler.afterQuietHours(c.getTimeInMillis());
        java.util.Calendar r = java.util.Calendar.getInstance();
        r.setTimeInMillis(t);
        assertEquals(5, r.get(java.util.Calendar.HOUR_OF_DAY));
        assertEquals(11, r.get(java.util.Calendar.DAY_OF_MONTH));
        c.set(2026, 5, 10, 12, 0, 0);
        assertEquals(c.getTimeInMillis(), PrayerScheduler.afterQuietHours(c.getTimeInMillis()));
    }
}
