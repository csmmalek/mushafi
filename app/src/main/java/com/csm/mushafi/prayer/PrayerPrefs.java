package com.csm.mushafi.prayer;

import android.content.Context;
import android.content.SharedPreferences;

/** إعدادات الصلاة والتنبيهات (محلية على الجهاز). */
public final class PrayerPrefs {
    private static final String FILE = "mushafi_prayer";

    private final SharedPreferences p;

    public PrayerPrefs(Context context) {
        p = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** كتم الإشعارات بعد الأذان مدة قصيرة (يتطلب إذن «عدم الإزعاج»). */
    public boolean dndOn() {
        return p.getBoolean("dnd", false);
    }

    public void setDnd(boolean on) {
        p.edit().putBoolean("dnd", on).apply();
    }

    public int dndMinutes() {
        return p.getInt("dnd_min", 20);
    }

    public void setDndMinutes(int m) {
        p.edit().putInt("dnd_min", m).apply();
    }

    /** وضع المقاطعة السابق لنعيده؛ -1 إن لم نكن قد غيّرناه. */
    public int dndPrevFilter() {
        return p.getInt("dnd_prev", -1);
    }

    public void setDndPrevFilter(int f) {
        p.edit().putInt("dnd_prev", f).apply();
    }

    public boolean hasLocation() {
        return p.contains("lat") && p.contains("lon");
    }

    public double lat() {
        return Double.longBitsToDouble(p.getLong("lat", 0));
    }

    public double lon() {
        return Double.longBitsToDouble(p.getLong("lon", 0));
    }

    public void setLocation(double lat, double lon) {
        p.edit().putLong("lat", Double.doubleToLongBits(lat)).putLong("lon", Double.doubleToLongBits(lon)).apply();
    }

    public PrayerTimes.Method method() {
        if (!p.getBoolean("mwl_migrated", false)) {
            // رابطة العالم الإسلامي هي الطريقة المعتمدة؛ يُنقل إليها مرة واحدة ثم يبقى اختيار المستخدم.
            p.edit().putInt("method", PrayerTimes.Method.MWL.ordinal()).putBoolean("mwl_migrated", true).apply();
        }
        int i = p.getInt("method", PrayerTimes.Method.MWL.ordinal());
        PrayerTimes.Method[] all = PrayerTimes.Method.values();
        return all[Math.max(0, Math.min(i, all.length - 1))];
    }

    public int methodIndex() {
        return method().ordinal();
    }

    public void setMethod(int index) {
        p.edit().putInt("method", index).apply();
    }

    /** 1 جمهور، 2 حنفي. */
    public int asrFactor() {
        return p.getInt("asr", 1);
    }

    public void setAsrFactor(int f) {
        p.edit().putInt("asr", f == 2 ? 2 : 1).apply();
    }

    /** هل التنبيه مفعّل لهذه الصلاة (الشروق افتراضياً مطفأ). */
    public boolean alertOn(int prayer) {
        return p.getBoolean("alert" + prayer, prayer != PrayerTimes.SUNRISE);
    }

    public void setAlert(int prayer, boolean on) {
        p.edit().putBoolean("alert" + prayer, on).apply();
    }

    /** معرّف الأذان المختار (فارغ = نغمة الإشعار فقط). */
    public String adhanId() {
        return p.getString("adhan", "");
    }

    public String adhanFajrId() {
        return p.getString("adhanFajr", "");
    }

    public void setAdhan(String id) {
        p.edit().putString("adhan", id).apply();
    }

    public void setAdhanFajr(String id) {
        p.edit().putString("adhanFajr", id).apply();
    }

    /** دقائق بين تذكيرات الصلاة على النبي (0 = متوقف). */
    public int salawatMinutes() {
        return p.getInt("salawat", 0);
    }

    public void setSalawatMinutes(int m) {
        p.edit().putInt("salawat", m).apply();
    }

    /** دقائق بين الأدعية العائمة (0 = متوقف). */
    public int duaMinutes() {
        return p.getInt("dua", 0);
    }

    public void setDuaMinutes(int m) {
        p.edit().putInt("dua", m).apply();
    }

    /** نطق «اللهم صل على محمد» صوتياً مع تذكير الصلاة على النبي. */
    public boolean salawatVoice() {
        return p.getBoolean("salawat_voice", true);
    }

    public void setSalawatVoice(boolean on) {
        p.edit().putBoolean("salawat_voice", on).apply();
    }

    /** اسم المدينة المختارة (فارغ إن كان الموقع من GPS). */
    public String city() {
        return p.getString("city", "");
    }

    public void setCity(String name) {
        p.edit().putString("city", name).apply();
    }

    /** تعديل يدوي لوقت الصلاة بالدقائق (سالب = أبكر)، بين -60 و+60. */
    public int offset(int prayer) {
        return p.getInt("offset_" + prayer, 0);
    }

    public void setOffset(int prayer, int minutes) {
        p.edit().putInt("offset_" + prayer, Math.max(-60, Math.min(60, minutes))).apply();
    }

    public int[] offsets() {
        int[] o = new int[PrayerTimes.COUNT];
        for (int i = 0; i < o.length; i++) {
            o[i] = offset(i);
        }
        return o;
    }
}
