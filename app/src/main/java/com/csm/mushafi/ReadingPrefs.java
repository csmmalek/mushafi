package com.csm.mushafi;

import android.content.Context;
import android.content.SharedPreferences;

/** تفضيلات القراءة المحلية: آخر موضع، حجم الخط، ومدة الختمة. */
public final class ReadingPrefs {
    private static final String FILE = "mushafi_reading";
    private static final String KEY_SURAH = "last_surah";
    private static final String KEY_AYAH = "last_ayah";
    private static final String KEY_FONT = "font_sp";
    private static final String KEY_KHATMAH_DAYS = "khatmah_days";
    private static final String KEY_UI_FONT = "ui_font";
    private static final String KEY_UI_TEXT_PERCENT = "ui_text_percent";
    private static final String KEY_QURAN_LINE_SPACING = "quran_line_spacing";
    private static final String KEY_REDUCE_MOTION = "reduce_motion";
    private static final String KEY_HAPTICS = "haptics_enabled";

    static final int MIN_UI_TEXT_PERCENT = 85;
    static final int MAX_UI_TEXT_PERCENT = 125;
    static final int MIN_QURAN_LINE_SPACING = 80;
    static final int MAX_QURAN_LINE_SPACING = 120;

    static final int DEFAULT_FONT = 24;
    static final int MIN_FONT = 16;
    static final int MAX_FONT = 36;

    private final SharedPreferences prefs;

    ReadingPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    int lastSurah() {
        return prefs.getInt(KEY_SURAH, 0);
    }

    int lastAyah() {
        return prefs.getInt(KEY_AYAH, 0);
    }

    void saveLast(int surah, int ayah) {
        prefs.edit().putInt(KEY_SURAH, surah).putInt(KEY_AYAH, ayah).apply();
    }

    int fontSp() {
        return Math.max(MIN_FONT, Math.min(MAX_FONT, prefs.getInt(KEY_FONT, DEFAULT_FONT)));
    }

    void saveFontSp(int sp) {
        prefs.edit().putInt(KEY_FONT, Math.max(MIN_FONT, Math.min(MAX_FONT, sp))).apply();
    }

    /** حجم نص الواجهة بالنسبة المئوية؛ لا يطبّق على خط المصحف. */
    int uiTextPercent() {
        return Math.max(MIN_UI_TEXT_PERCENT,
                Math.min(MAX_UI_TEXT_PERCENT, prefs.getInt(KEY_UI_TEXT_PERCENT, 100)));
    }

    void saveUiTextPercent(int percent) {
        prefs.edit().putInt(KEY_UI_TEXT_PERCENT,
                Math.max(MIN_UI_TEXT_PERCENT, Math.min(MAX_UI_TEXT_PERCENT, percent))).apply();
    }

    /** 0 = خط النظام، 1 = IBM Plex Sans Arabic. */
    int uiFont() {
        return Math.max(0, Math.min(1, prefs.getInt(KEY_UI_FONT, 0)));
    }

    void saveUiFont(int font) {
        prefs.edit().putInt(KEY_UI_FONT, Math.max(0, Math.min(1, font))).apply();
    }

    /** تباعد أسطر القراءة الحرة؛ لا يغيّر تخطيط المصحف المطابق ذي الخمسة عشر سطراً. */
    int quranLineSpacingPercent() {
        return Math.max(MIN_QURAN_LINE_SPACING,
                Math.min(MAX_QURAN_LINE_SPACING, prefs.getInt(KEY_QURAN_LINE_SPACING, 100)));
    }

    void saveQuranLineSpacingPercent(int percent) {
        prefs.edit().putInt(KEY_QURAN_LINE_SPACING,
                Math.max(MIN_QURAN_LINE_SPACING, Math.min(MAX_QURAN_LINE_SPACING, percent))).apply();
    }

    boolean reduceMotion() {
        return prefs.getBoolean(KEY_REDUCE_MOTION, false);
    }

    void saveReduceMotion(boolean enabled) {
        prefs.edit().putBoolean(KEY_REDUCE_MOTION, enabled).apply();
    }

    boolean haptics() {
        return prefs.getBoolean(KEY_HAPTICS, true);
    }

    void saveHaptics(boolean enabled) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply();
    }

    /** تُستخدم من نظام الحركة دون إنشاء كائن تفضيلات لكل إطار. */
    public static boolean reduceMotion(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getBoolean(KEY_REDUCE_MOTION, false);
    }

    /** مقياس خط الصفحة بالنسبة المئوية (60–160)، 100 = الحجم الذي يملأ الصفحة. */
    int pageFontPercent() {
        return Math.max(60, Math.min(160, prefs.getInt("page_font_percent", 100)));
    }

    void savePageFontPercent(int percent) {
        prefs.edit().putInt("page_font_percent", Math.max(60, Math.min(160, percent))).apply();
    }

    /** عرض الصفحات سطراً بسطر كمصحف المدينة (الافتراضي). */
    boolean exactLayout() {
        return prefs.getBoolean("exactLayout", true);
    }

    void saveExactLayout(boolean on) {
        prefs.edit().putBoolean("exactLayout", on).apply();
    }

    /** صوت تقليب الصفحة (الافتراضي مفعّل). */
    boolean pageSound() {
        return prefs.getBoolean("pageSound", true);
    }

    void savePageSound(boolean on) {
        prefs.edit().putBoolean("pageSound", on).apply();
    }

    boolean kashida() {
        return prefs.getBoolean("kashida", true);
    }

    void saveKashida(boolean on) {
        prefs.edit().putBoolean("kashida", on).apply();
    }

    int appTheme() {
        if (!prefs.getBoolean("ramadan_default", false)) {
            prefs.edit().putBoolean("ramadan_default", true).putInt("app_theme", AppThemes.RAMADAN).apply();
        }
        return Math.max(0, Math.min(AppThemes.COUNT - 1, prefs.getInt("app_theme", 0)));
    }

    void saveAppTheme(int index) {
        prefs.edit().putInt("app_theme", index).apply();
    }

    String readerReciter() {
        return prefs.getString("reader_reciter", "alafasy");
    }

    void saveReaderReciter(String id) {
        prefs.edit().putString("reader_reciter", id).apply();
    }

    int pageTheme() {
        return prefs.getInt("page_theme", 0);
    }

    void savePageTheme(int index) {
        prefs.edit().putInt("page_theme", index).apply();
    }

    boolean keepScreenOn() {
        return prefs.getBoolean("keep_screen_on", false);
    }

    void saveKeepScreenOn(boolean on) {
        prefs.edit().putBoolean("keep_screen_on", on).apply();
    }

    /** عرض الحروف المقطعة بعلامات المد العثمانية (مفعّل افتراضياً؛ عند الإيقاف يُعرض نص الملف حرفياً). */
    boolean muqattaatUthmani() {
        return prefs.getBoolean("muqattaat_uthmani", true);
    }

    void saveMuqattaatUthmani(boolean on) {
        prefs.edit().putBoolean("muqattaat_uthmani", on).apply();
    }

    int khatmahDays() {
        return prefs.getInt(KEY_KHATMAH_DAYS, 0);
    }

    void saveKhatmahDays(int days) {
        prefs.edit().putInt(KEY_KHATMAH_DAYS, days).apply();
    }
}
