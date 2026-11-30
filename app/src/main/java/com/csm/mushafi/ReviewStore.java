package com.csm.mushafi;

import android.content.Context;
import android.content.SharedPreferences;

import com.csm.mushafi.quran.ReviewScheduler;
import com.csm.mushafi.quran.ReviewScheduler.Card;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** حفظ تقييمات الآيات على الجهاز فقط (SharedPreferences)، وحساب المستحق للمراجعة. */
final class ReviewStore {
    private static final String FILE = "mushafi_review";
    private static final String KEY = "cards";

    private final SharedPreferences prefs;

    ReviewStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static long today() {
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        long now = System.currentTimeMillis();
        return Math.floorDiv(now + tz.getOffset(now), 86_400_000L);
    }

    private Map<Integer, Card> load() {
        Map<Integer, Card> map = new LinkedHashMap<>();
        for (Card c : ReviewScheduler.decode(prefs.getString(KEY, ""))) {
            map.put(c.key(), c);
        }
        return map;
    }

    synchronized void rate(int surah, int ayah, boolean right) {
        Map<Integer, Card> map = load();
        Card next = ReviewScheduler.rate(map.get(surah * 1000 + ayah), surah, ayah, right, today());
        map.put(next.key(), next);
        prefs.edit().putString(KEY, ReviewScheduler.encode(map.values())).apply();
    }

    /** الآيات المستحقة اليوم مرتبة بالسورة ثم الآية. */
    List<Card> due() {
        long today = today();
        List<Card> out = new ArrayList<>();
        for (Card c : load().values()) {
            if (ReviewScheduler.isDue(c, today)) {
                out.add(c);
            }
        }
        Collections.sort(out, (a, b) -> a.key() - b.key());
        return out;
    }

    int total() {
        return load().size();
    }

    int mastered() {
        int n = 0;
        for (Card c : load().values()) {
            if (ReviewScheduler.isMastered(c)) {
                n++;
            }
        }
        return n;
    }
}
