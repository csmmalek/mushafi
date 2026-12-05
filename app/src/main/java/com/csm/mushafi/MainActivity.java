package com.csm.mushafi;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import com.csm.mushafi.update.UpdateChecker;
import com.csm.mushafi.update.UpdateInstaller;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.widget.Button;
import android.widget.TextView;


import com.csm.mushafi.data.QuranRepository;
import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.quran.QuranIntegrityException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * المرحلة الثالثة: التحقق من النص القرآني واستيراده، ثم فتح القارئ أو الفهرس.
 * الأزرار غير المنفذة بعد (التلاوات والمحفوظات والإعدادات) تبقى معطّلة.
 */
public class MainActivity extends BaseActivity {

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private TextView statusText;
    private Button btnContinue;
    private Button btnQuran;
    private Button btnRetry;
    private ReadingPrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new ReadingPrefs(this);

        statusText = findViewById(R.id.status_text);
        btnContinue = findViewById(R.id.btn_continue);
        btnQuran = findViewById(R.id.btn_quran);
        btnRetry = findViewById(R.id.btn_retry);
        Button btnSearch = findViewById(R.id.btn_search);
        Button btnKhatmah = findViewById(R.id.btn_khatmah);
        Button btnBookmarks = findViewById(R.id.btn_bookmarks);
        Button btnRecitations = findViewById(R.id.btn_recitations);
        Button btnDownloads = findViewById(R.id.btn_downloads);
        Button btnSettings = findViewById(R.id.btn_settings);

        int[] disabledControls = {};
        for (int id : disabledControls) {
            View v = findViewById(id);
            v.setEnabled(false);
            v.setAlpha(0.55f);
        }

        btnContinue.setOnClickListener(v -> openContinueReading());
        btnQuran.setOnClickListener(v ->
                startActivity(new Intent(this, SurahListActivity.class)));
        btnRetry.setOnClickListener(v -> loadQuran());
        btnSearch.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        btnKhatmah.setOnClickListener(v -> startActivity(new Intent(this, KhatmahActivity.class)));
        btnBookmarks.setOnClickListener(v -> startActivity(new Intent(this, BookmarksActivity.class)));
        btnRecitations.setOnClickListener(v -> startActivity(new Intent(this, LibraryActivity.class)));
        // التلاوات تعتمد على الإنترنت فقط، ولا تتعطل بسبب تحميل النص القرآني.
        btnRecitations.setEnabled(true);
        btnRecitations.setAlpha(1f);
        btnDownloads.setOnClickListener(v -> startActivity(new Intent(this, DownloadsActivity.class)));
        btnDownloads.setEnabled(true);
        findViewById(R.id.btn_tasbih).setOnClickListener(v ->
                startActivity(new Intent(this, TasbihActivity.class)));
        findViewById(R.id.btn_adhkar).setOnClickListener(v ->
                startActivity(new Intent(this, AdhkarActivity.class)));
        findViewById(R.id.btn_review).setOnClickListener(v ->
                startActivity(new Intent(this, ReviewActivity.class)));
        findViewById(R.id.btn_qibla).setOnClickListener(v ->
                startActivity(new Intent(this, QiblaActivity.class)));
        findViewById(R.id.btn_stats).setOnClickListener(v ->
                startActivity(new Intent(this, StatsActivity.class)));
        findViewById(R.id.btn_calendar).setOnClickListener(v ->
                startActivity(new Intent(this, WirdActivity.class)));
        findViewById(R.id.btn_prayer).setOnClickListener(v ->
                startActivity(new Intent(this, PrayerActivity.class)));
        findViewById(R.id.btn_help).setOnClickListener(v ->
                startActivity(new Intent(this, HelpActivity.class)));
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        btnDownloads.setAlpha(1f);

        setupDrawer();
        setupBottomNav();
        setupCarousel();
        showContinueLabel();
        loadQuran();
        com.csm.mushafi.prayer.PrayerScheduler.rescheduleAll(this);
        if (new ReadingPrefs(this).appTheme() == AppThemes.RAMADAN) {
            findViewById(R.id.ornament_bar).setVisibility(View.VISIBLE);
            swing(findViewById(R.id.lantern_start), 0);
            swing(findViewById(R.id.lantern_end), 900);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        int dueCount = new ReviewStore(this).due().size();
        ((Button) findViewById(R.id.btn_review)).setText(dueCount > 0
                ? getString(R.string.btn_review_count, ArabicDigits.format(dueCount))
                : getString(R.string.btn_review));
        showContinueLabel();
        checkForUpdate();
        com.csm.mushafi.content.ContentUpdater.runAsync(this);
        showAnnouncement();
    }

    /** إعلان من حزمة المحتوى (announcement.json: id + text)، يُعرض مرة واحدة لكل id. */
    private void showAnnouncement() {
        try (java.io.InputStream in = com.csm.mushafi.content.ContentStore.open(this, "announcement.json")) {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            org.json.JSONObject o = new org.json.JSONObject(new String(bos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8));
            int id = o.optInt("id", 0);
            String text = o.optString("text", "").trim();
            android.content.SharedPreferences p = getSharedPreferences("content_prefs", MODE_PRIVATE);
            if (id > 0 && !text.isEmpty() && id > p.getInt("shown_announcement", 0) && !isFinishing()) {
                p.edit().putInt("shown_announcement", id).apply();
                new AlertDialog.Builder(this).setMessage(text).setPositiveButton(android.R.string.ok, null).show();
            }
        } catch (Exception ignored) {
            // لا إعلان
        }
    }

    private androidx.drawerlayout.widget.DrawerLayout drawer;

    /** بطاقة آية اليوم: النص من قاعدة القرآن المتحقق منها بعد اكتمال الاستيراد. */
    private void showAyahOfDay() {
        final int[] ref = com.csm.mushafi.quran.AyahOfDay.forDay(java.time.LocalDate.now().getDayOfYear());
        io.execute(() -> {
            try {
                java.util.List<com.csm.mushafi.data.AyahEntity> list = new QuranRepository(this).dao().ayahsOfSurah(ref[0]);
                if (ref[1] > list.size()) {
                    return;
                }
                String text = list.get(ref[1] - 1).text + " ﴿" + ArabicDigits.format(ref[1]) + "﴾";
                main.post(() -> bindAyahOfDay(ref, text));
            } catch (Exception ignored) {
                // البطاقة تبقى مخفية
            }
        });
    }

    private void bindAyahOfDay(int[] ref, String text) {
        if (isFinishing()) {
            return;
        }
        String name = SurahNames.name(this, ref[0]);
        String caption = getString(R.string.surah_name_format, name) + " • " + ArabicDigits.format(ref[1]);
        ((TextView) findViewById(R.id.ayah_day_text)).setText(text);
        ((TextView) findViewById(R.id.ayah_day_caption)).setText(caption);
        findViewById(R.id.ayah_day_card).setVisibility(View.VISIBLE);
        findViewById(R.id.ayah_day_open).setOnClickListener(v -> {
            Intent i = new Intent(this, PageReaderActivity.class);
            i.putExtra(ReaderActivity.EXTRA_SURAH, ref[0]);
            i.putExtra(ReaderActivity.EXTRA_AYAH, ref[1]);
            startActivity(i);
        });
        findViewById(R.id.ayah_day_share).setOnClickListener(v -> {
            try {
                java.io.File f = com.csm.mushafi.share.AyahImage.save(this,
                        com.csm.mushafi.share.AyahImage.render(this, text, caption));
                android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".update", f);
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("image/png");
                send.putExtra(Intent.EXTRA_STREAM, uri);
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(send, getString(R.string.share_title)));
            } catch (Exception e) {
                Toast.makeText(this, R.string.share_image_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupBottomNav() {
        findViewById(R.id.nav_home).setOnClickListener(v ->
                ((android.widget.ScrollView) findViewById(R.id.main_scroll)).smoothScrollTo(0, 0));
        int[][] map = {{R.id.nav_quran, R.id.btn_quran}, {R.id.nav_recitations, R.id.btn_recitations},
                {R.id.nav_adhkar, R.id.btn_adhkar}, {R.id.nav_prayer, R.id.btn_prayer}};
        for (int[] m : map) {
            findViewById(m[0]).setOnClickListener(v -> {
                View t = findViewById(m[1]);
                if (t.isEnabled()) {
                    t.performClick();
                }
            });
        }
    }

    private void setupDrawer() {
        drawer = findViewById(R.id.main_drawer);
        findViewById(R.id.btn_drawer).setOnClickListener(v -> drawer.openDrawer(android.view.Gravity.START));
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (drawer != null) {
            drawer.closeDrawers();
        }
    }

    /** شريط منزلق: البطاقة الوسطى كبيرة ومضيئة وما حولها أصغر وأخفت، مع التقاط تلقائي عند رفع الإصبع ودخول متتابع. */
    private void setupCarousel() {
        final android.widget.HorizontalScrollView scroll = findViewById(R.id.main_carousel);
        final android.view.ViewGroup row = findViewById(R.id.carousel_row);
        final float density = getResources().getDisplayMetrics().density;
        scroll.post(() -> {
            int pad = Math.max(0, (scroll.getWidth() - row.getChildAt(0).getWidth()) / 2);
            scroll.setPadding(pad, (int) (12 * density), pad, (int) (12 * density));
            scroll.scrollTo(rtlStart(scroll, row), 0);
            applyCarouselScale(scroll, row);
            for (int i = 0; i < row.getChildCount(); i++) {
                View c = row.getChildAt(i);
                float dx = (i % 2 == 0 ? 1 : -1) * 90 * density;
                c.setTranslationX(c.getTranslationX() + dx);
                c.setTranslationY(40 * density);
                c.setAlpha(0f);
                c.animate().translationX(0).translationY(0).alpha(1f).setStartDelay(80L * i)
                        .setDuration(520).setInterpolator(new android.view.animation.OvershootInterpolator(1.1f))
                        .setUpdateListener(a -> applyCarouselScale(scroll, row)).start();
            }
        });
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> applyCarouselScale(scroll, row));
        scroll.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == android.view.MotionEvent.ACTION_UP || ev.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                scroll.postDelayed(() -> snapCarousel(scroll, row), 120);
            }
            return false;
        });
    }

    private static int rtlStart(android.widget.HorizontalScrollView scroll, android.view.ViewGroup row) {
        return scroll.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL
                ? Math.max(0, row.getWidth() + scroll.getPaddingLeft() + scroll.getPaddingRight() - scroll.getWidth()) : 0;
    }

    private static void applyCarouselScale(android.widget.HorizontalScrollView scroll, android.view.ViewGroup row) {
        float center = scroll.getScrollX() + scroll.getWidth() / 2f - scroll.getPaddingLeft() + scroll.getPaddingLeft();
        for (int i = 0; i < row.getChildCount(); i++) {
            View c = row.getChildAt(i);
            float cc = scroll.getPaddingLeft() + c.getLeft() + c.getWidth() / 2f;
            float d = Math.min(1f, Math.abs(cc - center) / (scroll.getWidth() * 0.55f));
            float sc = 1f - 0.2f * d;
            c.setScaleX(sc);
            c.setScaleY(sc);
            c.setRotationY((cc < center ? 1 : -1) * 14f * d);
            c.setCameraDistance(9000f);
            c.setTranslationZ((1f - d) * 12f);
            c.setAlpha(Math.max(0.0f, 1f - 0.45f * d) * (c.getAlpha() >= 0.999f || c.getAlpha() <= 0.001f ? 1f : 1f));
        }
    }

    private static void snapCarousel(android.widget.HorizontalScrollView scroll, android.view.ViewGroup row) {
        float center = scroll.getScrollX() + scroll.getWidth() / 2f;
        float best = Float.MAX_VALUE;
        int target = scroll.getScrollX();
        for (int i = 0; i < row.getChildCount(); i++) {
            View c = row.getChildAt(i);
            float cc = scroll.getPaddingLeft() + c.getLeft() + c.getWidth() / 2f;
            if (Math.abs(cc - center) < best) {
                best = Math.abs(cc - center);
                target = (int) (cc - scroll.getWidth() / 2f);
            }
        }
        scroll.smoothScrollTo(Math.max(0, target), 0);
    }

    private static boolean updateChecked;

    private String currentVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0";
        }
    }

    /** مرة واحدة لكل تشغيل: إن وُجد إصدار أحدث تظهر رسالة التحديث. */
    private void checkForUpdate() {
        if (updateChecked) {
            return;
        }
        updateChecked = true;
        UpdateChecker.check(currentVersion(), info -> {
            if (info != null && !isFinishing()) {
                showUpdateDialog(info);
            }
        });
    }

    private void showUpdateDialog(UpdateChecker.Info info) {
        String msg = getString(R.string.update_message, info.version, currentVersion());
        if (!info.notes.isEmpty()) {
            msg += "\n\n" + info.notes;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.update_title)
                .setMessage(msg)
                .setPositiveButton(R.string.update_now, (d, w) -> startUpdate(info))
                .setNegativeButton(R.string.update_later, null)
                .show();
    }

    private void startUpdate(UpdateChecker.Info info) {
        if (!getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(this, R.string.update_allow, Toast.LENGTH_LONG).show();
            updateChecked = false; // يُعاد العرض عند الرجوع
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        ProgressDialog pd = new ProgressDialog(this);
        pd.setCancelable(false);
        pd.setMessage(getString(R.string.update_downloading, ArabicDigits.format(0)));
        pd.show();
        UpdateInstaller.download(this, info, new UpdateInstaller.Listener() {
            @Override
            public void onProgress(int percent) {
                pd.setMessage(getString(R.string.update_downloading, ArabicDigits.format(percent)));
            }

            @Override
            public void onReady(java.io.File apk) {
                pd.dismiss();
                UpdateInstaller.install(MainActivity.this, apk);
            }

            @Override
            public void onError(String reason) {
                pd.dismiss();
                Toast.makeText(MainActivity.this, R.string.update_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** يعرض آخر موضع قراءة محفوظ تحت عنوان زر المتابعة، أو نصاً بديلاً إن لم توجد قراءة سابقة. */
    private void showContinueLabel() {
        int surah = prefs.lastSurah();
        String second = surah > 0
                ? getString(R.string.continue_position,
                        ArabicDigits.format(surah), ArabicDigits.format(prefs.lastAyah()))
                : getString(R.string.continue_from_start);
        String title = getString(R.string.btn_continue);
        SpannableString label = new SpannableString(title + "\n" + second);
        label.setSpan(new RelativeSizeSpan(0.7f), title.length() + 1, label.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        btnContinue.setText(label);
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }

    private void openContinueReading() {
        Intent intent = new Intent(this, PageReaderActivity.class);
        int surah = prefs.lastSurah();
        if (surah > 0) {
            intent.putExtra(ReaderActivity.EXTRA_SURAH, surah);
            intent.putExtra(ReaderActivity.EXTRA_AYAH, prefs.lastAyah());
        } else {
            intent.putExtra(ReaderActivity.EXTRA_SURAH, 1);
            intent.putExtra(ReaderActivity.EXTRA_AYAH, 1);
        }
        startActivity(intent);
    }

    private void loadQuran() {
        setQuranControlsEnabled(false);
        btnRetry.setVisibility(View.GONE);
        statusText.setText(R.string.quran_loading);

        io.execute(() -> {
            try {
                new QuranRepository(getApplicationContext()).verifyAndImportIfNeeded();
                main.post(() -> {
                    statusText.setText(R.string.quran_ready);
                    setQuranControlsEnabled(true);
                    showAyahOfDay();
                });
            } catch (QuranIntegrityException e) {
                showError(e.getMessage());
            } catch (RuntimeException e) {
                showError(getString(R.string.quran_error_generic));
            }
        });
    }

    private void showError(String message) {
        main.post(() -> {
            statusText.setText(message);
            btnRetry.setVisibility(View.VISIBLE);
            setQuranControlsEnabled(false);
        });
    }

    private void setQuranControlsEnabled(boolean enabled) {
        btnContinue.setEnabled(enabled);
        btnQuran.setEnabled(enabled);
        btnContinue.setAlpha(enabled ? 1f : 0.55f);
        btnQuran.setAlpha(enabled ? 1f : 0.55f);
        findViewById(R.id.btn_search).setEnabled(enabled);
        findViewById(R.id.btn_khatmah).setEnabled(enabled);
        findViewById(R.id.btn_bookmarks).setEnabled(enabled);
    }

    /** الفانوس يتأرجح برفق من نقطة تعليقه. */
    private void swing(View lantern, long delay) {
        lantern.post(() -> {
            lantern.setPivotX(lantern.getWidth() / 2f);
            lantern.setPivotY(0f);
            if (com.csm.mushafi.view.Motion.reduced(this)) {
                return;
            }
            android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofFloat(lantern, View.ROTATION, -4f, 4f);
            a.setDuration(2800);
            a.setStartDelay(delay);
            a.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            a.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            a.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            a.start();
        });
    }
}
