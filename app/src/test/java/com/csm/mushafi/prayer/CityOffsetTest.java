package com.csm.mushafi.prayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

public class CityOffsetTest {
    @Test
    public void offsetsShiftTimesInMinutes() {
        long[] t = {1_000_000L, 2_000_000L, 3_000_000L, 4_000_000L, 5_000_000L, 6_000_000L};
        long[] r = PrayerScheduler.applyOffsets(t, new int[]{0, 0, 5, -3, 0, 60});
        assertEquals(t[0], r[0]);
        assertEquals(t[2] + 300_000L, r[2]);
        assertEquals(t[3] - 180_000L, r[3]);
        assertEquals(t[5] + 3_600_000L, r[5]);
    }

    @Test
    public void bundledCitiesAreValidAndIncludeAden() throws Exception {
        File f = new File("src/main/assets/cities.json");
        String json = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        List<CityList.Country> all = CityList.parse(json);
        assertTrue(all.size() >= 30);
        boolean aden = false;
        int total = 0;
        for (CityList.Country c : all) {
            for (CityList.City city : c.cities) {
                total++;
                if (city.name.equals("عدن")) {
                    aden = true;
                    assertEquals(12.78, city.lat, 0.1);
                    assertEquals(45.04, city.lon, 0.1);
                }
            }
        }
        assertTrue(aden);
        assertTrue(total >= 200);
    }

    @Test
    public void adhanCatalogueHasHundredsOfEntries() throws Exception {
        File f = new File("src/main/assets/adhan-catalogue.json");
        String json = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        List<AdhanCatalogue.Entry> e = AdhanCatalogue.parse(json);
        assertTrue(e.size() > 200);
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (AdhanCatalogue.Entry x : e) {
            assertTrue(ids.add(x.id));
            assertEquals(64, x.sha256.length());
        }
    }
}
