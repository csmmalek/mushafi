package com.csm.mushafi.prayer;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * اختيار الأدعية للرسائل العائمة والتذكيرات من ملف أذكار التطبيق (assets/adhkar.json) فقط،
 * فلا يُكتب أي نص ديني في الكود. المدة المعروضة تتناسب مع طول النص بين 5 و10 ثوانٍ.
 */
public final class DuaPicker {

    public static final long MIN_MS = 5000;
    public static final long MAX_MS = 10000;
    private static final int SALAWAT_CATEGORY = 25;

    private DuaPicker() {
    }

    /** يصلح للعرض الجانبي: قصير بما يكفي، وليس آية (آيات الأذكار بإملاء مختلف عن مصحف التطبيق). */
    public static boolean suitable(String text) {
        if (text == null) {
            return false;
        }
        String t = text.trim();
        return t.length() >= 12 && t.length() <= 260 && t.indexOf('﴿') < 0 && t.indexOf('﴾') < 0;
    }

    /** مدة العرض: 5 ثوانٍ كحد أدنى، وتزيد 40 مللي ثانية لكل حرف حتى 10 ثوانٍ. */
    public static long durationMs(String text) {
        long ms = MIN_MS + (long) text.trim().length() * 40L;
        return Math.max(MIN_MS, Math.min(MAX_MS, ms));
    }

    public static String pick(List<String> all, Random random) {
        return all.isEmpty() ? null : all.get(random.nextInt(all.size()));
    }

    /** أذكار وأدعية مشهورة: الاستغفار والتسبيح والكرب والهم والدين وجوامع الدعاء وما بعد الصلاة. */
    static final int[] WELL_KNOWN = {26, 27, 34, 35, 41, 43, 44, 128, 129, 130, 132};
    /** أذكار الصباح والمساء + الاستيقاظ. */
    static final int[] MORNING = {1, 3};
    static final int[] EVENING = {1};
    static final int[] NIGHT = {2, 28};

    /** الفئات المناسبة لساعة اليوم: صباحاً أذكار الصباح، مساءً أذكار المساء، ليلاً أذكار النوم، وإلا المشهورة. */
    static int[] categoriesFor(int hour) {
        if (hour >= 5 && hour < 10) {
            return MORNING;
        }
        if (hour >= 16 && hour < 20) {
            return EVENING;
        }
        if (hour >= 22 || hour < 4) {
            return NIGHT;
        }
        return WELL_KNOWN;
    }

    static List<String> extractSuitable(String json) throws Exception {
        return extractFrom(json, null);
    }

    static List<String> extractFrom(String json, int[] ids) throws Exception {
        List<String> out = new ArrayList<>();
        JSONArray cats = new JSONArray(json);
        for (int i = 0; i < cats.length(); i++) {
            if (ids != null && !contains(ids, cats.getJSONObject(i).getInt("id"))) {
                continue;
            }
            JSONArray items = cats.getJSONObject(i).getJSONArray("a");
            for (int j = 0; j < items.length(); j++) {
                String x = clean(items.getJSONObject(j).optString("x", ""));
                if (x != null && suitable(x)) {
                    out.add(x);
                }
            }
        }
        return out;
    }

    private static boolean contains(int[] ids, int id) {
        for (int x : ids) {
            if (x == id) {
                return true;
            }
        }
        return false;
    }

    /** يقبل الدعاء الخالص فقط: المحاط بـ (( )) دون سرد الراوي، ويزيل الأقواس. */
    static String clean(String raw) {
        String t = raw.trim();
        if (!t.startsWith("((")) {
            return null;
        }
        int end = t.lastIndexOf("))");
        if (end < 2 || t.indexOf("))") != end) {
            return null;
        }
        return t.substring(2, end).trim();
    }

    /** أول جملة من نص الصلاة على النبي (قبل أول فاصلة) لتُنطق صوتياً. */
    public static String shortSalawat(String full) {
        int cut = full.indexOf('،');
        String s = cut > 0 ? full.substring(0, cut) : full;
        return s.trim();
    }

    static String extractSalawat(String json) throws Exception {
        JSONArray cats = new JSONArray(json);
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.getJSONObject(i);
            if (c.getInt("id") == SALAWAT_CATEGORY && c.getJSONArray("a").length() > 0) {
                String raw = c.getJSONArray("a").getJSONObject(0).optString("x", "");
                String x = clean(raw);
                return x != null ? x : raw.trim();
            }
        }
        return null;
    }

    private static String read(Context context) throws Exception {
        try (InputStream in = com.csm.mushafi.content.ContentStore.open(context, "adhkar.json")) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    public static String randomDua(Context context) {
        try {
            String json = read(context);
            int hour = java.time.LocalTime.now().getHour();
            List<String> pool = extractFrom(json, categoriesFor(hour));
            if (pool.isEmpty()) {
                pool = extractFrom(json, WELL_KNOWN);
            }
            return pick(pool, new Random());
        } catch (Exception e) {
            return null;
        }
    }

    /** نص الصلاة على النبي من فئتها في ملف الأذكار؛ null إن لم توجد. */
    public static String salawatText(Context context) {
        try {
            return extractSalawat(read(context));
        } catch (Exception e) {
            return null;
        }
    }
}
