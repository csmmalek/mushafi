package com.csm.mushafi.content;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Iterator;

/**
 * تحديث المحتوى الصامت: يقرأ content/manifest.json من المستودع، وإن كان إصداره أحدث
 * يحمّل الملفات المتغيرة فقط، ويتحقق من SHA-256 وسلامة JSON، ثم يستبدلها ذرياً.
 * أي فشل يترك النسخة الحالية كما هي.
 */
public final class ContentUpdater {

    public static final String BASE = "https://raw.githubusercontent.com/csmmalek/mushafi/main/content/";
    private static final long MIN_INTERVAL_MS = 6L * 60 * 60 * 1000;
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static volatile boolean running;

    private ContentUpdater() {
    }

    public static void runAsync(Context context) {
        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("content_prefs", Context.MODE_PRIVATE);
        if (running || System.currentTimeMillis() - p.getLong("last_check", 0) < MIN_INTERVAL_MS) {
            return;
        }
        running = true;
        new Thread(() -> {
            try {
                p.edit().putLong("last_check", System.currentTimeMillis()).apply();
                apply(app, p, fetch(BASE + "manifest.json"));
            } catch (Exception ignored) {
                // بلا إنترنت أو خطأ: تبقى النسخة الحالية
            } finally {
                running = false;
            }
        }, "content-update").start();
    }

    static void apply(Context app, SharedPreferences p, byte[] manifestBytes) throws Exception {
        JSONObject m = new JSONObject(new String(manifestBytes, StandardCharsets.UTF_8));
        int version = m.getInt("version");
        if (version <= p.getInt("version", 0)) {
            return;
        }
        JSONObject files = m.getJSONObject("files");
        Iterator<String> it = files.keys();
        while (it.hasNext()) {
            String name = it.next();
            if (!ContentStore.allowed(name)) {
                continue;
            }
            String sha = files.getJSONObject(name).getString("sha256");
            File dest = ContentStore.file(app, name);
            if (dest.isFile() && sha.equalsIgnoreCase(sha256(read(dest)))) {
                continue;
            }
            byte[] data = fetch(BASE + name);
            if (!sha.equalsIgnoreCase(sha256(data)) || !validJson(data)) {
                return; // لا يُطبَّق نصف التحديث
            }
            File tmp = new File(dest.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(data);
            }
            if (!tmp.renameTo(dest)) {
                tmp.delete();
                return;
            }
        }
        p.edit().putInt("version", version).apply();
    }

    static boolean validJson(byte[] data) {
        try {
            String s = new String(data, StandardCharsets.UTF_8).trim();
            if (s.startsWith("[")) {
                new JSONArray(s);
            } else {
                new JSONObject(s);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static String sha256(byte[] data) throws Exception {
        byte[] h = MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : h) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static byte[] read(File f) throws Exception {
        try (InputStream in = new java.io.FileInputStream(f)) {
            return readAll(in);
        }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
            if (bos.size() > MAX_BYTES) {
                throw new java.io.IOException("too large");
            }
        }
        return bos.toByteArray();
    }

    private static byte[] fetch(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        try {
            if (c.getResponseCode() != 200) {
                throw new java.io.IOException("http " + c.getResponseCode());
            }
            try (InputStream in = c.getInputStream()) {
                return readAll(in);
            }
        } finally {
            c.disconnect();
        }
    }
}
