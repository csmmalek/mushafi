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
        setupHeaderCollapse();
        setupCarousel();
        showContinueLabel();
        loadQuran();
        com.csm.mushafi.prayer.PrayerScheduler.rescheduleAll(this);
        com.csm.mushafi.status.StatusScheduler.ensure(this);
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
        refreshStatus();
        main.removeCallbacks(ticker);
        main.post(ticker);
        startLanternMotion();
    }

    @Override
    protected void onPause() {
        super.onPause();
        main.removeCallbacks(ticker);
        for (int id : new int[]{R.id.lantern_start, R.id.lantern_end, R.id.ornament_bar}) {
            View v = findViewById(id);
            if (v != null) {
                v.animate().cancel();
            }
        }
        for (android.animation.Animator a : motion) {
            a.cancel();
        }
        motion.clear();
    }

    private final java.util.List<android.animation.Animator> motion = new java.util.ArrayList<>();

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updatePrayerCard();
            main.postDelayed(this, 1000);
        }
    };

    /** فوانيس تتأرجح من نقطة التعليق وتتوهج، والمسجد يتنفس بهدوء. */
    private void startLanternMotion() {
        for (android.animation.Animator a : motion) {
            a.cancel();
        }
        motion.clear();
        int[] ids = {R.id.lantern_start, R.id.lantern_end};
        for (int k = 0; k < ids.length; k++) {
            View v = findViewById(ids[k]);
            if (v == null) {
                continue;
            }
            v.setPivotX(v.getWidth() / 2f);
            v.setPivotY(0f);
            float amp = k == 0 ? 5f : -5f;
            android.animation.ObjectAnimator sway = android.animation.ObjectAnimator.ofFloat(v, View.ROTATION, -amp, amp);
            sway.setDuration(2600 + 400L * k);
            sway.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            sway.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            sway.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            sway.start();
            android.animation.ObjectAnimator glow = android.animation.ObjectAnimator.ofFloat(v, View.ALPHA, 0.82f, 1f);
            glow.setDuration(1700);
            glow.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            glow.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            glow.start();
            motion.add(sway);
            motion.add(glow);
        }
        View bar = findViewById(R.id.ornament_bar);
        if (bar instanceof android.view.ViewGroup) {
            View mosque = ((android.view.ViewGroup) bar).getChildAt(1);
            if (mosque != null) {
                android.animation.ObjectAnimator sx = android.animation.ObjectAnimator.ofFloat(mosque, View.SCALE_X, 1f, 1.035f);
                android.animation.ObjectAnimator sy = android.animation.ObjectAnimator.ofFloat(mosque, View.SCALE_Y, 1f, 1.035f);
                for (android.animation.ObjectAnimator a : new android.animation.ObjectAnimator[]{sx, sy}) {
                    a.setDuration(3200);
                    a.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                    a.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                    a.start();
                    motion.add(a);
                }
            }
        }
    }

    private static String arabicDigits(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            sb.append(c >= '0' && c <= '9' ? (char) ('\u0660' + (c - '0')) : c);
        }
        return sb.toString();
    }

    private void refreshStatus() {
        final int goalPages = com.csm.mushafi.stats.DailyGoal.get(this);
        int pages = new com.csm.mushafi.stats.ReadingStats(this).pagesOn(java.time.LocalDate.now());
        ((TextView) findViewById(R.id.today_reading_value)).setText(getString(R.string.today_reading_value,
                ArabicDigits.format(pages), ArabicDigits.format(goalPages)));
        ((com.csm.mushafi.view.RingView) findViewById(R.id.ring_reading)).setProgress(pages / (float) goalPages);
        updatePrayerCard();
    }

    /** الصلاة القادمة وعدّاد تنازلي حي؛ تُخفى البطاقة إن لم يُحدَّد الموقع بعد. */
    private void updatePrayerCard() {
        com.csm.mushafi.prayer.PrayerPrefs pp = new com.csm.mushafi.prayer.PrayerPrefs(this);
        View card = findViewById(R.id.card_next_prayer);
        if (!pp.hasLocation()) {
            card.setVisibility(View.GONE);
            return;
        }
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        java.time.LocalDate d = java.time.LocalDate.now();
        long now = System.currentTimeMillis();
        long[] today = com.csm.mushafi.prayer.PrayerTimes.compute(d.getYear(), d.getMonthValue(), d.getDayOfMonth(),
                pp.lat(), pp.lon(), tz, pp.method(), pp.asrFactor());
        java.time.LocalDate n = d.plusDays(1);
        long[] tomorrow = com.csm.mushafi.prayer.PrayerTimes.compute(n.getYear(), n.getMonthValue(), n.getDayOfMonth(),
                pp.lat(), pp.lon(), tz, pp.method(), pp.asrFactor());
        int[] order = {com.csm.mushafi.prayer.PrayerTimes.FAJR, com.csm.mushafi.prayer.PrayerTimes.DHUHR,
                com.csm.mushafi.prayer.PrayerTimes.ASR, com.csm.mushafi.prayer.PrayerTimes.MAGHRIB,
                com.csm.mushafi.prayer.PrayerTimes.ISHA};
        long prev = now - 6L * 3_600_000L;
        long next = 0;
        int nextIdx = -1;
        if (today != null) {
            for (int i : order) {
                if (today[i] > now) {
                    next = today[i];
                    nextIdx = i;
                    break;
                }
                prev = today[i];
            }
        }
        if (nextIdx < 0 && tomorrow != null) {
            nextIdx = com.csm.mushafi.prayer.PrayerTimes.FAJR;
            next = tomorrow[nextIdx];
        }
        if (nextIdx < 0 || next <= now) {
            card.setVisibility(View.GONE);
            return;
        }
        long left = next - now;
        long h = left / 3_600_000L;
        long m = (left / 60_000L) % 60;
        long sec = (left / 1000L) % 60;
        ((TextView) findViewById(R.id.next_prayer_name)).setText(getString(R.string.next_prayer_format,
                getResources().getStringArray(R.array.prayer_names)[nextIdx]));
        ((TextView) findViewById(R.id.next_prayer_countdown)).setText(arabicDigits(
                String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, sec)));
        ((com.csm.mushafi.view.RingView) findViewById(R.id.ring_prayer))
                .setProgressNow(Math.max(0f, Math.min(1f, (now - prev) / (float) Math.max(1, next - prev))));
        card.setVisibility(View.VISIBLE);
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
                String text = list.get(ref[1] - 1).text + " \u06DD" + ArabicDigits.format(ref[1]);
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

    /** عند التمرير يخفت رأس المسجد ويتحرك أبطأ من المحتوى فيتقلص تدريجياً. */
    private void setupHeaderCollapse() {
        final View bar = findViewById(R.id.ornament_bar);
        final float range = 170 * getResources().getDisplayMetrics().density;
        ((android.widget.ScrollView) findViewById(R.id.main_scroll)).setOnScrollChangeListener((v, x, y, ox, oy) -> {
            float f = Math.min(1f, y / range);
            bar.setTranslationY(y * 0.45f);
            bar.setAlpha(1f - f);
            bar.setScaleX(1f - 0.15f * f);
            bar.setScaleY(1f - 0.15f * f);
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
            updateDots(centerIndex(scroll, row));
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
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            applyCarouselScale(scroll, row);
            updateDots(centerIndex(scroll, row));
        });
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

    private void updateDots(int active) {
        android.view.ViewGroup dots = findViewById(R.id.carousel_dots);
        android.view.ViewGroup row = findViewById(R.id.carousel_row);
        float d = getResources().getDisplayMetrics().density;
        if (dots.getChildCount() != row.getChildCount()) {
            dots.removeAllViews();
            for (int i = 0; i < row.getChildCount(); i++) {
                View dot = new View(this);
                android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams((int) (8 * d), (int) (8 * d));
                lp.setMargins((int) (4 * d), 0, (int) (4 * d), 0);
                dot.setLayoutParams(lp);
                dots.addView(dot);
            }
        }
        for (int i = 0; i < dots.getChildCount(); i++) {
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            g.setColor(i == active ? 0xFFF0C85A : 0x55FFFFFF);
            View dot = dots.getChildAt(i);
            dot.setBackground(g);
            dot.setScaleX(i == active ? 1.4f : 1f);
            dot.setScaleY(i == active ? 1.4f : 1f);
        }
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

    private static int centerIndex(android.widget.HorizontalScrollView scroll, android.view.ViewGroup row) {
        float center = scroll.getScrollX() + scroll.getWidth() / 2f;
        int best = 0;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < row.getChildCount(); i++) {
            View c = row.getChildAt(i);
            float dd = Math.abs(scroll.getPaddingLeft() + c.getLeft() + c.getWidth() / 2f - center);
            if (dd < bd) {
                bd = dd;
                best = i;
            }
        }
        return best;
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
