package com.csm.mushafi.quran;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * جدولة المراجعة بنظام الصناديق (لايتنر): الإصابة ترفع الآية صندوقاً وتؤجّل مراجعتها،
 * والخطأ يعيدها إلى الصندوق الأول لتُراجَع اليوم. منطق نقي بلا اعتماد على أندرويد ليسهل اختباره.
 * الأيام تُمرَّر كرقم يوم (أيام منذ 1970) حتى لا يعتمد الحساب على الساعة.
 */
public final class ReviewScheduler {

    /** الفاصل بالأيام لكل صندوق (0 = اليوم التالي للإصابة الأولى). */
    public static final int[] INTERVALS = {1, 2, 4, 8, 16, 32};
    public static final int MASTERED_BOX = 4;

    private ReviewScheduler() {
    }

    public static final class Card {
        public final int surah;
        public final int ayah;
        public final int box;
        public final long due;

        public Card(int surah, int ayah, int box, long due) {
            this.surah = surah;
            this.ayah = ayah;
            this.box = box;
            this.due = due;
        }

        public int key() {
            return surah * 1000 + ayah;
        }
    }

    /** بطاقة جديدة بعد تقييم: prev قد تكون null لآية لم تُقيَّم من قبل. */
    public static Card rate(Card prev, int surah, int ayah, boolean right, long today) {
        if (!right) {
            return new Card(surah, ayah, 0, today);
        }
        int box = prev == null ? 0 : Math.min(prev.box + 1, INTERVALS.length - 1);
        return new Card(surah, ayah, box, today + INTERVALS[box]);
    }

    public static boolean isDue(Card card, long today) {
        return card.due <= today;
    }

    public static boolean isMastered(Card card) {
        return card.box >= MASTERED_BOX;
    }

    /** صيغة التخزين: «سورة:آية:صندوق:يوم» مفصولة بفاصلة منقوطة. */
    public static String encode(Collection<Card> cards) {
        StringBuilder sb = new StringBuilder();
        for (Card c : cards) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(c.surah).append(':').append(c.ayah).append(':').append(c.box).append(':').append(c.due);
        }
        return sb.toString();
    }

    /** يقرأ ما حُفظ، ويتجاوز أي عنصر تالف دون أن يفشل. */
    public static List<Card> decode(String text) {
        List<Card> out = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return out;
        }
        for (String part : text.split(";")) {
            String[] f = part.split(":");
            if (f.length != 4) {
                continue;
            }
            try {
                int s = Integer.parseInt(f[0]);
                int a = Integer.parseInt(f[1]);
                int b = Integer.parseInt(f[2]);
                long d = Long.parseLong(f[3]);
                if (s < 1 || s > 114 || a < 1 || a > 286 || b < 0 || b >= INTERVALS.length) {
                    continue;
                }
                out.add(new Card(s, a, b, d));
            } catch (NumberFormatException ignored) {
                // عنصر تالف
            }
        }
        return out;
    }
}
