package com.csm.mushafi.backup;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.Map;
import java.util.Set;

/** نسخ احتياطي لإعدادات التطبيق وتقدّمه (تفضيلات الجهاز فقط) إلى ملف JSON، واستعادته. */
public final class BackupManager {
    public static final int VERSION = 1;

    private BackupManager() {
    }

    /** ملفات النظام والمكتبات لا تدخل في النسخة. */
    static boolean included(String name) {
        return !(name.startsWith("androidx.") || name.startsWith("com.google")
                || name.startsWith("WebView") || name.startsWith("Mushafi_internal"));
    }

    public static String export(Context c) throws Exception {
        File dir = new File(c.getApplicationInfo().dataDir, "shared_prefs");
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
                all.put(name, dump(c.getSharedPreferences(name, Context.MODE_PRIVATE)));
            }
        }
        root.put("prefs", all);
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

    /** يعيد القيم من النسخة؛ يرجع عدد الإعدادات المستعادة، ويرمي استثناءً إن لم يكن الملف نسخة مصحفي. */
    public static int restore(Context c, String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (!"mushafi".equals(root.optString("app")) || root.optInt("version", 0) > VERSION) {
            throw new IllegalArgumentException("not a Mushafi backup");
        }
        JSONObject all = root.getJSONObject("prefs");
        int count = 0;
        java.util.Iterator<String> files = all.keys();
        while (files.hasNext()) {
            String name = files.next();
            if (!included(name)) {
                continue;
            }
            JSONObject items = all.getJSONObject(name);
            SharedPreferences.Editor ed = c.getSharedPreferences(name, Context.MODE_PRIVATE).edit();
            java.util.Iterator<String> keys = items.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                JSONObject it = items.getJSONObject(k);
                switch (it.getString("t")) {
                    case "b":
                        ed.putBoolean(k, it.getBoolean("v"));
                        break;
                    case "i":
                        ed.putInt(k, it.getInt("v"));
                        break;
                    case "l":
                        ed.putLong(k, Long.parseLong(it.getString("v")));
                        break;
                    case "f":
                        ed.putFloat(k, Float.parseFloat(it.getString("v")));
                        break;
                    case "s":
                        ed.putString(k, it.getString("v"));
                        break;
                    case "set":
                        JSONArray a = it.getJSONArray("v");
                        java.util.HashSet<String> set = new java.util.HashSet<>();
                        for (int i = 0; i < a.length(); i++) {
                            set.add(a.getString(i));
                        }
                        ed.putStringSet(k, set);
                        break;
                    default:
                        continue;
                }
                count++;
            }
            ed.commit();
        }
        return count;
    }
}
