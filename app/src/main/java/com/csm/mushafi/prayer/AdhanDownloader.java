package com.csm.mushafi.prayer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.csm.mushafi.download.Mp3Check;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** تنزيل ملف أذان مع التحقق من الحجم والبصمة (SHA-256) والترويسة قبل اعتماده. */
public final class AdhanDownloader {

    public interface Listener {
        void onProgress(String id, int percent);

        void onDone(String id);

        void onError(String id, String reason);
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Set<String> RUNNING = Collections.synchronizedSet(new HashSet<>());

    private AdhanDownloader() {
    }

    public static boolean isRunning(String id) {
        return RUNNING.contains(id);
    }

    public static void download(Context context, AdhanCatalogue.Entry e, Listener l) {
        Context app = context.getApplicationContext();
        if (!RUNNING.add(e.id)) {
            return;
        }
        POOL.execute(() -> {
            File part = new File(AdhanCatalogue.dir(app), e.id + ".part");
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(e.url).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(20000);
                conn.setRequestProperty("User-Agent", "Mushafi");
                int code = conn.getResponseCode();
                if (code != 200) {
                    throw new IllegalStateException("HTTP " + code);
                }
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                long total = 0;
                int lastPct = -1;
                byte[] head = new byte[3];
                try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        if (total == 0) {
                            System.arraycopy(buf, 0, head, 0, Math.min(3, n));
                        }
                        out.write(buf, 0, n);
                        md.update(buf, 0, n);
                        total += n;
                        int pct = (int) Math.min(99, total * 100 / Math.max(1, e.bytes));
                        if (pct != lastPct) {
                            lastPct = pct;
                            final int shown = pct;
                            MAIN.post(() -> l.onProgress(e.id, shown));
                        }
                    }
                }
                if (total != e.bytes) {
                    throw new IllegalStateException("size");
                }
                if (!Mp3Check.looksLikeMp3(head)) {
                    throw new IllegalStateException("format");
                }
                if (!hex(md.digest()).equalsIgnoreCase(e.sha256)) {
                    throw new IllegalStateException("checksum");
                }
                File dest = AdhanCatalogue.file(app, e);
                if (dest.exists() && !dest.delete()) {
                    throw new IllegalStateException("replace");
                }
                if (!part.renameTo(dest)) {
                    throw new IllegalStateException("rename");
                }
                MAIN.post(() -> l.onDone(e.id));
            } catch (Exception ex) {
                //noinspection ResultOfMethodCallIgnored
                part.delete();
                String why = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                MAIN.post(() -> l.onError(e.id, why));
            } finally {
                RUNNING.remove(e.id);
            }
        });
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }
}
