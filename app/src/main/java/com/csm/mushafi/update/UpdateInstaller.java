package com.csm.mushafi.update;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ينزّل ملف APK إلى ذاكرة التطبيق المؤقتة ثم يسلّمه لمثبّت أندرويد. */
public final class UpdateInstaller {

    public interface Listener {
        void onProgress(int percent);

        void onReady(File apk);

        void onError(String reason);
    }

    private static final ExecutorService POOL = Executors.newSingleThreadExecutor();
    private static Handler main;

    private static Handler main() {
        if (main == null) {
            main = new Handler(Looper.getMainLooper());
        }
        return main;
    }

    private UpdateInstaller() {
    }

    public static void download(Context context, UpdateChecker.Info info, Listener l) {
        Context app = context.getApplicationContext();
        POOL.execute(() -> {
            File dir = new File(app.getCacheDir(), "updates");
            File[] old = dir.listFiles();
            if (old != null) {
                for (File f : old) {
                    f.delete();
                }
            }
            dir.mkdirs();
            File apk = new File(dir, "mushafi-" + info.version + ".apk");
            File part = new File(dir, "update.part");
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(info.apkUrl).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(20000);
                c.setRequestProperty("User-Agent", "Mushafi");
                if (c.getResponseCode() != 200) {
                    throw new IllegalStateException("HTTP " + c.getResponseCode());
                }
                long total = c.getContentLengthLong() > 0 ? c.getContentLengthLong() : info.size;
                long done = 0;
                int last = -1;
                try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                    byte[] buf = new byte[32 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        int p = total > 0 ? (int) (done * 100 / total) : 0;
                        if (p != last) {
                            last = p;
                            main().post(() -> l.onProgress(p));
                        }
                    }
                }
                if (total > 0 && done != total) {
                    throw new IllegalStateException("incomplete");
                }
                if (!part.renameTo(apk)) {
                    throw new IllegalStateException("rename");
                }
                main().post(() -> l.onReady(apk));
            } catch (Exception e) {
                part.delete();
                String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                main().post(() -> l.onError(msg));
            }
        });
    }

    /** يفتح مثبّت النظام؛ يتطلب أن يسمح المستخدم بالتثبيت من هذا التطبيق (يُعالج في الواجهة). */
    public static void install(Context context, File apk) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".update", apk);
        Intent i = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(i);
    }
}
