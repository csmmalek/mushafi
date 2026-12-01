package com.csm.mushafi.prayer;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** قائمة الأذان القابلة للتنزيل (من assets/adhan-catalogue.json) وحالة كل ملف على الجهاز. */
public final class AdhanCatalogue {

    public static final class Entry {
        public final String id;
        public final String name;
        public final boolean fajr;
        public final long bytes;
        public final String sha256;
        public final String url;

        Entry(String id, String name, boolean fajr, long bytes, String sha256, String url) {
            this.id = id;
            this.name = name;
            this.fajr = fajr;
            this.bytes = bytes;
            this.sha256 = sha256;
            this.url = url;
        }
    }

    private AdhanCatalogue() {
    }

    public static List<Entry> load(Context context) {
        List<Entry> out = new ArrayList<>();
        try (InputStream in = context.getAssets().open("adhan-catalogue.json")) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            out = parse(new String(bos.toByteArray(), StandardCharsets.UTF_8));
        } catch (Exception ignored) {
            // قائمة فارغة: لا أذان للتنزيل
        }
        return out;
    }

    static List<Entry> parse(String json) throws Exception {
        List<Entry> out = new ArrayList<>();
        JSONArray items = new JSONObject(json).getJSONArray("items");
        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.getJSONObject(i);
            String url = o.getString("url");
            if (!url.startsWith("https://")) {
                continue;
            }
            out.add(new Entry(o.getString("id"), o.getString("name"), o.optBoolean("fajr"),
                    o.getLong("bytes"), o.getString("sha256"), url));
        }
        return out;
    }

    public static File dir(Context context) {
        File d = new File(context.getFilesDir(), "adhan");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File file(Context context, Entry e) {
        return new File(dir(context), e.id + ".mp3");
    }

    public static boolean isDownloaded(Context context, Entry e) {
        File f = file(context, e);
        return f.isFile() && f.length() == e.bytes;
    }

    public static Entry find(Context context, String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (Entry e : load(context)) {
            if (e.id.equals(id)) {
                return e;
            }
        }
        return null;
    }
}
