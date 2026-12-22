package com.csm.mushafi.backup;

import android.content.Context;
import android.content.SharedPreferences;

import com.csm.mushafi.data.AppDatabase;
import com.csm.mushafi.data.BookmarkEntity;
import com.csm.mushafi.data.QuranDao;
import com.csm.mushafi.data.SurahEntity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * نسخة JSON محلية لإعدادات التطبيق وتقدّمه وعلاماته المرجعية.
 * يجب استدعاء التصدير والاستعادة من خيط خلفي لأنهما يقرآن/يكتبان Room.
 */
public final class BackupManager {
    /** الإصدار 2 يضيف العلامات المرجعية إلى نسخة الإعدادات ذات الإصدار 1. */
    public static final int VERSION = 2;

    private BackupManager() {
    }

    /** ملفات النظام والمكتبات لا تدخل في النسخة. */
    static boolean included(String name) {
        return !(name.startsWith("androidx.") || name.startsWith("com.google")
                || name.startsWith("WebView") || name.startsWith("Mushafi_internal"));
    }

    /** يصدّر التفضيلات والعلامات؛ لا يضمّن نص القرآن أو ملفات الصوت. */
    public static String export(Context c) throws Exception {
        Context app = c.getApplicationContext();
        File dir = new File(app.getApplicationInfo().dataDir, "shared_prefs");
        File[] files = dir.listFiles((d, n) -> n.endsWith(".xml"));
        JSONObject root = new JSONObject();
        root.put("app", "mushafi");
        root.put("version", VERSION);
        JSONObject all = new JSONObject();
        if (files != null) {
            for (File f : files) {
                String name = f.getName().substring(0, f.getName().length() - 4);
                if (!included(name)) {
                    continue;
                }
                all.put(name, dump(app.getSharedPreferences(name, Context.MODE_PRIVATE)));
            }
        }
        root.put("prefs", all);
        root.put("bookmarks", encodeBookmarks(AppDatabase.get(app).quranDao().allBookmarks()));
        return root.toString();
    }

    private static JSONObject dump(SharedPreferences p) throws Exception {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            Object v = e.getValue();
            JSONObject item = new JSONObject();
            if (v instanceof Boolean) {
                item.put("t", "b").put("v", v);
            } else if (v instanceof Integer) {
                item.put("t", "i").put("v", v);
            } else if (v instanceof Long) {
                item.put("t", "l").put("v", String.valueOf(v));
            } else if (v instanceof Float) {
                item.put("t", "f").put("v", String.valueOf(v));
            } else if (v instanceof String) {
                item.put("t", "s").put("v", v);
            } else if (v instanceof Set) {
                JSONArray a = new JSONArray();
                for (Object s : (Set<?>) v) {
                    a.put(String.valueOf(s));
                }
                item.put("t", "set").put("v", a);
            } else {
                continue;
            }
            o.put(e.getKey(), item);
        }
        return o;
    }

    /** Pure JSON encoder, kept separate so the bookmark backup format can be tested without Android. */
    static JSONArray encodeBookmarks(List<BookmarkEntity> bookmarks) throws Exception {
        JSONArray array = new JSONArray();
        for (BookmarkEntity bookmark : bookmarks) {
            JSONObject item = new JSONObject();
            item.put("surah", bookmark.surah);
            item.put("ayah", bookmark.ayah);
            item.put("label", bookmark.label);
            item.put("createdAt", bookmark.createdAt);
            array.put(item);
        }
        return array;
    }

    /** Import DTO deliberately excludes the local auto-generated Room id. */
    static final class BookmarkBackup {
        final int surah;
        final int ayah;
        final String label;
        final long createdAt;

        BookmarkBackup(int surah, int ayah, String label, long createdAt) {
            this.surah = surah;
            this.ayah = ayah;
            this.label = label;
            this.createdAt = createdAt;
        }
    }

    static List<BookmarkBackup> decodeBookmarkPayload(JSONObject root, int version) throws Exception {
        JSONArray array = root.optJSONArray("bookmarks");
        if (array == null) {
            if (version >= 2) {
                throw new IllegalArgumentException("missing bookmarks in version 2 backup");
            }
            return new ArrayList<>(); // Version 1 backups contained preferences only.
        }
        return decodeBookmarks(array);
    }

    static List<BookmarkBackup> decodeBookmarks(JSONArray array) throws Exception {
        List<BookmarkBackup> result = new ArrayList<>(array.length());
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            int surah = item.getInt("surah");
            int ayah = item.getInt("ayah");
            if (surah < 1 || surah > 114 || ayah < 1 || ayah > 6236) {
                throw new IllegalArgumentException("bookmark reference out of range");
            }
            String ref = surah + ":" + ayah;
            if (!seen.add(ref)) {
                throw new IllegalArgumentException("duplicate bookmark reference");
            }
            String label = item.optString("label", "");
            long createdAt = item.has("createdAt") ? item.getLong("createdAt") : 0L;
            if (createdAt < 0) {
                throw new IllegalArgumentException("invalid bookmark timestamp");
            }
            result.add(new BookmarkBackup(surah, ayah, label, createdAt));
        }
        return result;
    }

    /**
     * Restores preferences and merges bookmarks by surah/ayah. Existing bookmarks absent from the
     * backup are deliberately retained; a matching bookmark gets the imported label and timestamp.
     * Version 1 files remain supported.
     */
    public static int restore(Context c, String json) throws Exception {
        JSONObject root = new JSONObject(json);
        int version = root.optInt("version", 0);
        if (!"mushafi".equals(root.optString("app")) || version < 1 || version > VERSION) {
            throw new IllegalArgumentException("not a supported Mushafi backup");
        }

        // Decode and validate the entire payload before changing any local state.
        Map<String, Map<String, Object>> preferences = decodePreferences(root.getJSONObject("prefs"));
        List<BookmarkBackup> bookmarks = decodeBookmarkPayload(root, version);
        Context app = c.getApplicationContext();
        AppDatabase db = AppDatabase.get(app);
        QuranDao dao = db.quranDao();
        if (!bookmarks.isEmpty()) {
            // On first launch the index may still be importing; verify/rebuild only Quran cache tables
            // from the pinned asset before validating references. Bookmarks and downloads are untouched.
            new com.csm.mushafi.data.QuranRepository(app).verifyAndImportIfNeeded();
        }
        validateBookmarkReferences(dao, bookmarks);

        if (!bookmarks.isEmpty()) {
            db.runInTransaction(() -> {
                for (BookmarkBackup bookmark : bookmarks) {
                    long id = dao.insertBookmark(new BookmarkEntity(
                            bookmark.surah, bookmark.ayah, bookmark.label, bookmark.createdAt));
                    if (id == -1) {
                        dao.updateBookmarkAtPosition(bookmark.surah, bookmark.ayah,
                                bookmark.label, bookmark.createdAt);
                    }
                }
            });
        }

        int restored = applyPreferences(app, preferences);
        return restored + bookmarks.size();
    }

    private static Map<String, Map<String, Object>> decodePreferences(JSONObject all) throws Exception {
        Map<String, Map<String, Object>> decoded = new LinkedHashMap<>();
        java.util.Iterator<String> files = all.keys();
        while (files.hasNext()) {
            String name = files.next();
            if (!included(name)) {
                continue;
            }
            JSONObject items = all.getJSONObject(name);
            Map<String, Object> values = new LinkedHashMap<>();
            java.util.Iterator<String> keys = items.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject item = items.getJSONObject(key);
                Object value;
                switch (item.getString("t")) {
                    case "b":
                        value = item.getBoolean("v");
                        break;
                    case "i":
                        value = item.getInt("v");
                        break;
                    case "l":
                        value = Long.parseLong(item.getString("v"));
                        break;
                    case "f":
                        value = Float.parseFloat(item.getString("v"));
                        break;
                    case "s":
                        value = item.getString("v");
                        break;
                    case "set":
                        JSONArray array = item.getJSONArray("v");
                        Set<String> set = new HashSet<>();
                        for (int i = 0; i < array.length(); i++) {
                            set.add(array.getString(i));
                        }
                        value = set;
                        break;
                    default:
                        continue;
                }
                values.put(key, value);
            }
            decoded.put(name, values);
        }
        return decoded;
    }

    private static int applyPreferences(Context app, Map<String, Map<String, Object>> preferences)
            throws Exception {
        int count = 0;
        for (Map.Entry<String, Map<String, Object>> file : preferences.entrySet()) {
            SharedPreferences.Editor editor = app.getSharedPreferences(
                    file.getKey(), Context.MODE_PRIVATE).edit();
            for (Map.Entry<String, Object> entry : file.getValue().entrySet()) {
                Object value = entry.getValue();
                if (value instanceof Boolean) {
                    editor.putBoolean(entry.getKey(), (Boolean) value);
                } else if (value instanceof Integer) {
                    editor.putInt(entry.getKey(), (Integer) value);
                } else if (value instanceof Long) {
                    editor.putLong(entry.getKey(), (Long) value);
                } else if (value instanceof Float) {
                    editor.putFloat(entry.getKey(), (Float) value);
                } else if (value instanceof String) {
                    editor.putString(entry.getKey(), (String) value);
                } else if (value instanceof Set) {
                    @SuppressWarnings("unchecked")
                    Set<String> set = (Set<String>) value;
                    editor.putStringSet(entry.getKey(), set);
                }
                count++;
            }
            if (!editor.commit()) {
                throw new IllegalStateException("failed to restore preferences: " + file.getKey());
            }
        }
        return count;
    }

    private static void validateBookmarkReferences(QuranDao dao, List<BookmarkBackup> bookmarks) {
        if (bookmarks.isEmpty()) {
            return;
        }
        List<SurahEntity> rows = dao.allSurahs();
        if (rows.size() != 114) {
            throw new IllegalStateException("Quran index is not ready for bookmark restore");
        }
        Map<Integer, Integer> counts = new HashMap<>();
        for (SurahEntity row : rows) {
            counts.put(row.number, row.ayahCount);
        }
        for (BookmarkBackup bookmark : bookmarks) {
            Integer ayahCount = counts.get(bookmark.surah);
            if (ayahCount == null || bookmark.ayah > ayahCount) {
                throw new IllegalArgumentException("bookmark does not refer to an ayah in this Quran index");
            }
        }
    }
}
