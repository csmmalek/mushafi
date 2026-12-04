package com.csm.mushafi.content;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * ملفات المحتوى القابلة للتحديث الصامت: تُقرأ من النسخة المحمّلة إن وُجدت، وإلا من assets المضمّنة.
 * لا يُحمَّل أي كود؛ بيانات JSON فقط وبأسماء مسموحة.
 */
public final class ContentStore {

    public static final Set<String> ALLOWED = new HashSet<>(Arrays.asList("adhkar.json", "announcement.json"));

    private ContentStore() {
    }

    static File dir(Context c) {
        File d = new File(c.getFilesDir(), "content");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File file(Context c, String name) {
        return new File(dir(c), name);
    }

    public static boolean allowed(String name) {
        return ALLOWED.contains(name);
    }

    /** يفتح المحتوى المحمّل إن كان سليماً، وإلا النسخة المضمّنة (قد تكون غير موجودة لبعض الملفات). */
    public static InputStream open(Context c, String name) throws IOException {
        File f = file(c, name);
        if (allowed(name) && f.isFile() && f.length() > 0) {
            return new FileInputStream(f);
        }
        return c.getAssets().open(name);
    }
}
