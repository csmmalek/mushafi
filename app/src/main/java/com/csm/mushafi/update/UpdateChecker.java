package com.csm.mushafi.update;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** يسأل GitHub عن آخر إصدار منشور (غير تجريبي) ويقارنه بالإصدار المثبّت. */
public final class UpdateChecker {

    public static final String API = "https://api.github.com/repos/csmmalek/mushafi/releases/latest";

    public static final class Info {
        public final String version;
        public final String notes;
        public final String apkUrl;
        public final long size;

        Info(String version, String notes, String apkUrl, long size) {
            this.version = version;
            this.notes = notes;
            this.apkUrl = apkUrl;
            this.size = size;
        }
    }

    public interface Callback {
        /** info == null إن كان الإصدار الحالي هو الأحدث أو تعذّر الفحص. */
        void onResult(Info info);
    }

    private static final ExecutorService POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private UpdateChecker() {
    }

    public static void check(String currentVersion, Callback cb) {
        POOL.execute(() -> {
            Info info = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "Mushafi");
                if (c.getResponseCode() == 200) {
                    try (InputStream in = c.getInputStream()) {
                        ByteArrayOutputStream out = new ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                        }
                        info = parse(out.toString(StandardCharsets.UTF_8.name()), currentVersion);
                    }
                }
            } catch (Exception ignored) {
                // بلا شبكة: لا رسالة ولا خطأ
            }
            Info result = info;
            MAIN.post(() -> cb.onResult(result));
        });
    }

    /** يُرجع معلومات التحديث إن كان أحدث من الحالي ويحمل ملف APK، وإلا null. */
    public static Info parse(String json, String currentVersion) throws Exception {
        JSONObject o = new JSONObject(json);
        if (o.optBoolean("draft") || o.optBoolean("prerelease")) {
            return null;
        }
        String tag = o.optString("tag_name", "");
        String version = tag.startsWith("v") ? tag.substring(1) : tag;
        if (!isNewer(version, currentVersion)) {
            return null;
        }
        JSONArray assets = o.optJSONArray("assets");
        if (assets == null) {
            return null;
        }
        for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.getJSONObject(i);
            String name = a.optString("name", "");
            String url = a.optString("browser_download_url", "");
            if (name.endsWith(".apk") && url.startsWith("https://")) {
                return new Info(version, o.optString("body", ""), url, a.optLong("size", 0));
            }
        }
        return null;
    }

    /** مقارنة رقمية لـ x.y.z؛ أي جزء غير رقمي يُعدّ صفراً. */
    public static boolean isNewer(String remote, String local) {
        String[] r = remote.split("\\.");
        String[] l = local.split("\\.");
        for (int i = 0; i < Math.max(r.length, l.length); i++) {
            int a = i < r.length ? num(r[i]) : 0;
            int b = i < l.length ? num(l[i]) : 0;
            if (a != b) {
                return a > b;
            }
        }
        return false;
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
