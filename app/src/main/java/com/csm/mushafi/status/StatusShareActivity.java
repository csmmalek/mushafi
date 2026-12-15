package com.csm.mushafi.status;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.csm.mushafi.R;

import java.io.File;

/**
 * شاشة شفافة تفتح واتساب (أو واتساب للأعمال) بالصورة المجهّزة. تظهر «حالتي» في قائمة واتساب
 * لاختيارها. إن لم يكن واتساب مثبتاً تُعرض قائمة المشاركة العامة.
 */
public final class StatusShareActivity extends Activity {
    static final String EXTRA_PATH = "path";
    private static final String[] WHATSAPP = {"com.whatsapp", "com.whatsapp.w4b"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            String path = getIntent().getStringExtra(EXTRA_PATH);
            File f = path == null ? null : new File(path);
            if (f == null || !f.isFile()) {
                Toast.makeText(this, R.string.status_image_missing, Toast.LENGTH_LONG).show();
            } else {
                share(f);
            }
        } catch (Exception e) {
            Toast.makeText(this, R.string.share_image_failed, Toast.LENGTH_LONG).show();
        }
        finish();
    }

    private void share(File f) {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".update", f);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/png");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.setClipData(ClipData.newRawUri("", uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        for (String pkg : WHATSAPP) {
            try {
                Intent direct = new Intent(send).setPackage(pkg);
                startActivity(direct);
                return;
            } catch (ActivityNotFoundException ignored) {
                // جرّب التطبيق التالي
            }
        }
        startActivity(Intent.createChooser(send, getString(R.string.share_title)));
    }
}
