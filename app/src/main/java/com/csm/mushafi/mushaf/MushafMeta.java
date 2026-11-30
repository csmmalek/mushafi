package com.csm.mushafi.mushaf;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

/**
 * أسماء السور وخريطة الآيات إلى صفحات المصحف (604 صفحة).
 * البيانات من assets/mushaf-meta.json، ولا تتضمن أي نص قرآني؛ النص يأتي من الملف الموثّق فقط.
 */
public final class MushafMeta {

    public static final int PAGES = 604;
    public static final int SURAHS = 114;

    private final String[] names;
    private final int[][] pages;
    private final List<List<int[]>> byPage;
    private final int[] juzByPage;
    private final int[] hizbByPage;

    private MushafMeta(String[] names, int[][] pages, int[] juzByPage, int[] hizbByPage) {
        this.names = names;
        this.pages = pages;
        this.juzByPage = juzByPage;
        this.hizbByPage = hizbByPage;
        this.byPage = new ArrayList<>(PAGES + 1);
        for (int p = 0; p <= PAGES; p++) {
            byPage.add(new ArrayList<>());
        }
        for (int s = 1; s <= SURAHS; s++) {
            for (int a = 1; a <= pages[s - 1].length; a++) {
                byPage.get(pages[s - 1][a - 1]).add(new int[]{s, a});
            }
        }
    }

    private static final class Raw {
        String[] names;
        int[][] pages;
        int[] juz;
        int[] hizb;
    }

    /** يقرأ البيانات ويرفضها إن كانت ناقصة أو غير مرتبة. */
    public static MushafMeta parse(String json) {
        Raw raw = new Gson().fromJson(json, Raw.class);
        if (raw == null || raw.names == null || raw.pages == null
                || raw.names.length != SURAHS || raw.pages.length != SURAHS) {
            throw new IllegalArgumentException("mushaf meta must hold 114 surahs");
        }
        int previous = 1;
        boolean[] seen = new boolean[PAGES + 1];
        for (int s = 0; s < SURAHS; s++) {
            if (raw.names[s] == null || raw.names[s].isEmpty() || raw.pages[s].length == 0) {
                throw new IllegalArgumentException("surah " + (s + 1) + " is incomplete");
            }
            for (int page : raw.pages[s]) {
                if (page < 1 || page > PAGES || page < previous) {
                    throw new IllegalArgumentException("bad page " + page + " in surah " + (s + 1));
                }
                previous = page;
                seen[page] = true;
            }
        }
        for (int p = 1; p <= PAGES; p++) {
            if (!seen[p]) {
                throw new IllegalArgumentException("page " + p + " has no ayah");
            }
        }
        return new MushafMeta(raw.names, raw.pages, checkedIndex(raw.juz, 30), checkedIndex(raw.hizb, 60));
    }

    /** فهرس الصفحات إلى الجزء/الحزب: اختياري، لكن إن وُجد فيجب أن يكون كاملاً ومتصاعداً. */
    private static int[] checkedIndex(int[] values, int max) {
        if (values == null) {
            return null;
        }
        if (values.length != PAGES || values[0] != 1 || values[PAGES - 1] != max) {
            throw new IllegalArgumentException("page index must cover " + PAGES + " pages up to " + max);
        }
        for (int i = 1; i < PAGES; i++) {
            if (values[i] < values[i - 1] || values[i] > values[i - 1] + 1) {
                throw new IllegalArgumentException("page index jumps at page " + (i + 1));
            }
        }
        return values;
    }

    public boolean hasJuzIndex() {
        return juzByPage != null && hizbByPage != null;
    }

    /** رقم الجزء (1-30) الذي تقع فيه الصفحة. */
    public int juzOfPage(int page) {
        return juzByPage[page - 1];
    }

    /** رقم الحزب (1-60) الذي تقع فيه الصفحة. */
    public int hizbOfPage(int page) {
        return hizbByPage[page - 1];
    }

    /** أول صفحة يبدأ عندها الجزء. */
    public int firstPageOfJuz(int juz) {
        return firstPage(juzByPage, juz);
    }

    /** أول صفحة يبدأ عندها الحزب. */
    public int firstPageOfHizb(int hizb) {
        return firstPage(hizbByPage, hizb);
    }

    private static int firstPage(int[] byPage, int n) {
        for (int i = 0; i < PAGES; i++) {
            if (byPage[i] == n) {
                return i + 1;
            }
        }
        throw new IllegalArgumentException("no page for index " + n);
    }

    public String name(int surah) {
        return names[surah - 1];
    }

    public int ayahCount(int surah) {
        return pages[surah - 1].length;
    }

    public int pageOf(int surah, int ayah) {
        return pages[surah - 1][ayah - 1];
    }

    /** آيات الصفحة بالترتيب، كل عنصر {سورة، آية}. */
    public List<int[]> ayahsOnPage(int page) {
        return byPage.get(page);
    }
}
