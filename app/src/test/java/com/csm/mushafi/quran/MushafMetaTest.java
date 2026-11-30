package com.csm.mushafi.quran;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.csm.mushafi.mushaf.MushafMeta;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/** يقارن بيانات الصفحات وأسماء السور بالنص القرآني الموثّق (نفس الملف الذي يتحقق منه التطبيق). */
public class MushafMetaTest {

    private static MushafMeta meta() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("src/main/assets/mushaf-meta.json")),
                StandardCharsets.UTF_8);
        return MushafMeta.parse(json);
    }

    @Test
    public void ayahCountsMatchVerifiedQuranText() throws Exception {
        byte[] bytes = Files.readAllBytes(Paths.get("src/main/assets/quran-simple.txt"));
        QuranVerifier.Result result = QuranVerifier.parse(bytes, 6236, 114);
        int[] counts = new int[115];
        for (QuranVerifier.Verse v : result.verses) {
            counts[v.surah]++;
        }
        MushafMeta meta = meta();
        for (int s = 1; s <= 114; s++) {
            assertEquals("surah " + s, counts[s], meta.ayahCount(s));
        }
    }

    @Test
    public void everyPageHasAyahsAndTotalsMatch() throws Exception {
        MushafMeta meta = meta();
        int total = 0;
        for (int p = 1; p <= MushafMeta.PAGES; p++) {
            assertTrue("page " + p, !meta.ayahsOnPage(p).isEmpty());
            total += meta.ayahsOnPage(p).size();
        }
        assertEquals(6236, total);
        assertEquals(1, meta.pageOf(1, 1));
        assertEquals(MushafMeta.PAGES, meta.pageOf(114, meta.ayahCount(114)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsOutOfOrderPages() {
        StringBuilder names = new StringBuilder("[");
        StringBuilder pages = new StringBuilder("[");
        for (int i = 0; i < 114; i++) {
            names.append(i == 0 ? "" : ",").append("\"x\"");
            pages.append(i == 0 ? "" : ",").append(i == 0 ? "[2,1]" : "[3]");
        }
        MushafMeta.parse("{\"names\":" + names + "],\"pages\":" + pages + "]}");
    }

    @Test
    public void juzAndHizbIndexIsCompleteAndConsistent() throws Exception {
        MushafMeta meta = meta();
        assertTrue(meta.hasJuzIndex());
        assertEquals(1, meta.firstPageOfJuz(1));
        assertEquals(1, meta.firstPageOfHizb(1));
        int previousJuz = 0;
        for (int j = 1; j <= 30; j++) {
            int page = meta.firstPageOfJuz(j);
            assertTrue("juz " + j + " must start after juz " + (j - 1), page > previousJuz);
            assertEquals(j, meta.juzOfPage(page));
            previousJuz = page;
        }
        for (int h = 1; h <= 60; h++) {
            int page = meta.firstPageOfHizb(h);
            assertEquals("hizb " + h + " belongs to juz " + ((h + 1) / 2), (h + 1) / 2, meta.juzOfPage(page));
        }
        for (int p = 1; p <= 604; p++) {
            assertEquals((meta.hizbOfPage(p) + 1) / 2, meta.juzOfPage(p));
        }
    }
}
