package com.csm.mushafi;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.csm.mushafi.data.AppDatabase;
import com.csm.mushafi.data.DownloadDao;
import com.csm.mushafi.data.DownloadEntity;
import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.view.PageTheme;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** الإعدادات: المصادر والحقوق، والتخزين، وسياسة الخصوصية. */
public class SettingsActivity extends BaseActivity {
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private final androidx.activity.result.ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri == null) {
                    return;
                }
                android.content.ContentResolver resolver = getContentResolver();
                io.execute(() -> {
                    try (java.io.OutputStream out = resolver.openOutputStream(uri)) {
                        if (out == null) {
                            throw new java.io.IOException("No output stream for backup destination");
                        }
                        String json = com.csm.mushafi.backup.BackupManager.export(getApplicationContext());
                        out.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        out.flush();
                        main.post(() -> {
                            if (!isFinishing()) {
                                Toast.makeText(this, R.string.backup_exported, Toast.LENGTH_LONG).show();
                            }
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            if (!isFinishing()) {
                                Toast.makeText(this, R.string.backup_failed, Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                });
            });
    private final androidx.activity.result.ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) {
                    return;
                }
                android.content.ContentResolver resolver = getContentResolver();
                io.execute(() -> {
                    try (java.io.InputStream in = resolver.openInputStream(uri)) {
                        if (in == null) {
                            throw new java.io.IOException("No input stream for backup source");
                        }
                        String json = new String(readBackup(in), java.nio.charset.StandardCharsets.UTF_8);
                        int n = com.csm.mushafi.backup.BackupManager.restore(getApplicationContext(), json);
                        main.post(() -> {
                            if (isFinishing()) {
                                return;
                            }
                            Toast.makeText(this, getString(R.string.backup_restored, n), Toast.LENGTH_LONG).show();
                            finishAffinity();
                            startActivity(new Intent(this, MainActivity.class)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            if (!isFinishing()) {
                                Toast.makeText(this, R.string.backup_invalid, Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                });
            });


    private TextView storage;
    private Button clear;
    private DownloadDao dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        UiAssets.setStartIcon(this, (Button) findViewById(R.id.btn_backup_export), R.drawable.ui_icon_share, 20);
        UiAssets.setStartIcon(this, (Button) findViewById(R.id.btn_backup_import), R.drawable.ui_icon_cloud_sync, 20);
        ((TextView) findViewById(R.id.settings_version)).setText(
                getString(R.string.settings_version, BuildConfig.VERSION_NAME));
        dao = AppDatabase.get(getApplicationContext()).downloadDao();
        storage = findViewById(R.id.settings_storage);
        clear = findViewById(R.id.btn_clear_audio);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        bindReadingSettings();
        findViewById(R.id.btn_backup_export).setOnClickListener(v -> exportLauncher.launch("mushafi-backup.json"));
        findViewById(R.id.btn_backup_import).setOnClickListener(v -> importLauncher.launch(new String[]{"application/json", "text/plain", "*/*"}));
        clear.setOnClickListener(v -> confirmClear());
        refreshStorage();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStorage();
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }

    private static final int MAX_BACKUP_BYTES = 4 * 1024 * 1024;

    /** Bound imports from external document providers before parsing JSON. */
    private static byte[] readBackup(java.io.InputStream in) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > MAX_BACKUP_BYTES) {
                throw new java.io.IOException("Backup file is too large");
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private void refreshStorage() {
        io.execute(() -> {
            List<DownloadEntity> items = dao.all();
            long bytes = 0;
            int count = 0;
            for (DownloadEntity d : items) {
                if (DownloadEntity.COMPLETED.equals(d.state) && new File(d.path).exists()) {
                    bytes += new File(d.path).length();
                    count++;
                }
            }
            long total = bytes;
            int done = count;
            main.post(() -> {
                if (isFinishing()) {
                    return;
                }
                storage.setText(getString(R.string.settings_storage_format,
                        ArabicDigits.format(done), ArabicDigits.format((int) (total / (1024 * 1024)))));
                clear.setEnabled(done > 0);
            });
        });
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_clear_title)
                .setMessage(R.string.settings_clear_message)
                .setPositiveButton(R.string.btn_delete, (d, w) -> io.execute(() -> {
                    for (DownloadEntity item : dao.all()) {
                        new File(item.path).delete();
                        new File(item.path + ".part").delete();
                        dao.delete(item.id);
                    }
                    main.post(() -> {
                        Toast.makeText(this, R.string.settings_cleared, Toast.LENGTH_SHORT).show();
                        refreshStorage();
                    });
                }))
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void bindReadingSettings() {
        ReadingPrefs reading = new ReadingPrefs(this);
        int[] appIds = {R.id.app_theme_0, R.id.app_theme_1, R.id.app_theme_2,
                R.id.app_theme_3, R.id.app_theme_4, R.id.app_theme_5};
        RadioGroup appGroup = findViewById(R.id.settings_app_theme);
        appGroup.check(appIds[reading.appTheme()]);
        updateAppThemePreview(reading.appTheme());
        appGroup.setOnCheckedChangeListener((g, checkedId) -> {
            for (int i = 0; i < appIds.length; i++) {
                if (appIds[i] == checkedId && reading.appTheme() != i) {
                    updateAppThemePreview(i);
                    reading.saveAppTheme(i);
                    recreate();
                }
            }
        });

        int[] themeIds = {R.id.theme_0, R.id.theme_1, R.id.theme_2, R.id.theme_3};
        RadioGroup pageGroup = findViewById(R.id.settings_page_theme);
        int pageTheme = Math.max(0, Math.min(themeIds.length - 1, reading.pageTheme()));
        pageGroup.check(themeIds[pageTheme]);
        updatePageThemePreview(pageTheme);
        pageGroup.setOnCheckedChangeListener((g, checkedId) -> {
            for (int i = 0; i < themeIds.length; i++) {
                if (themeIds[i] == checkedId) {
                    updatePageThemePreview(i);
                    reading.savePageTheme(i);
                }
            }
        });

        bindTypographySettings(reading);

        TextView fontLabel = findViewById(R.id.settings_font_label);
        SeekBar fontSeek = findViewById(R.id.settings_font_seek);
        TextView pageFontNote = findViewById(R.id.settings_page_font_note);
        fontSeek.setProgress((reading.pageFontPercent() - 60) / 5);
        fontLabel.setText(getString(R.string.settings_font_size,
                ArabicDigits.format(reading.pageFontPercent())));
        Runnable updatePageFontAvailability = () -> {
            boolean exact = reading.exactLayout();
            fontSeek.setEnabled(!exact);
            pageFontNote.setVisibility(exact ? View.VISIBLE : View.GONE);
        };
        updatePageFontAvailability.run();
        fontSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int percent = 60 + progress * 5;
                fontLabel.setText(getString(R.string.settings_font_size, ArabicDigits.format(percent)));
                if (fromUser) {
                    reading.savePageFontPercent(percent);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });

        final TextView goalValue = findViewById(R.id.goal_value);
        final Runnable showGoal = () -> goalValue.setText(getString(R.string.settings_goal_value,
                ArabicDigits.format(com.csm.mushafi.stats.DailyGoal.get(this))));
        showGoal.run();
        findViewById(R.id.goal_plus).setOnClickListener(v -> {
            com.csm.mushafi.stats.DailyGoal.set(this, com.csm.mushafi.stats.DailyGoal.get(this) + 1);
            showGoal.run();
        });
        findViewById(R.id.goal_minus).setOnClickListener(v -> {
            com.csm.mushafi.stats.DailyGoal.set(this, com.csm.mushafi.stats.DailyGoal.get(this) - 1);
            showGoal.run();
        });

        com.csm.mushafi.view.UiSpriteSwitch wifiSwitch = findViewById(R.id.switch_wifi_only);
        wifiSwitch.setChecked(com.csm.mushafi.download.DownloadScheduler.wifiOnly(this));
        wifiSwitch.setOnCheckedChangeListener((b, on) ->
                com.csm.mushafi.download.DownloadScheduler.setWifiOnly(this, on));

        com.csm.mushafi.view.UiSpriteSwitch soundSwitch = findViewById(R.id.switch_page_sound);
        soundSwitch.setChecked(reading.pageSound());
        soundSwitch.setOnCheckedChangeListener((b, on) -> reading.savePageSound(on));

        com.csm.mushafi.view.UiSpriteSwitch exactSwitch = findViewById(R.id.switch_exact);
        exactSwitch.setChecked(reading.exactLayout());
        exactSwitch.setOnCheckedChangeListener((b, on) -> {
            reading.saveExactLayout(on);
            updatePageFontAvailability.run();
        });

        com.csm.mushafi.view.UiSpriteSwitch reduceMotion = findViewById(R.id.switch_reduce_motion);
        reduceMotion.setChecked(reading.reduceMotion());
        reduceMotion.setOnCheckedChangeListener((button, enabled) -> {
            reading.saveReduceMotion(enabled);
            recreate();
        });

        com.csm.mushafi.view.UiSpriteSwitch haptics = findViewById(R.id.switch_haptics);
        haptics.setChecked(reading.haptics());
        haptics.setOnCheckedChangeListener((button, enabled) -> reading.saveHaptics(enabled));

        com.csm.mushafi.view.UiSpriteSwitch kashida = findViewById(R.id.switch_kashida);
        kashida.setChecked(reading.kashida());
        kashida.setOnCheckedChangeListener((b, on) -> reading.saveKashida(on));
        com.csm.mushafi.view.UiSpriteSwitch keep = findViewById(R.id.switch_keep_screen);
        keep.setChecked(reading.keepScreenOn());
        keep.setOnCheckedChangeListener((b, on) -> reading.saveKeepScreenOn(on));
        com.csm.mushafi.view.UiSpriteSwitch muq = findViewById(R.id.switch_muqattaat);
        muq.setChecked(reading.muqattaatUthmani());
        muq.setOnCheckedChangeListener((b, on) -> reading.saveMuqattaatUthmani(on));
        setupStatusSection();
    }

    private void bindTypographySettings(ReadingPrefs reading) {
        int[] fontIds = {R.id.ui_font_system, R.id.ui_font_plex};
        RadioGroup fontGroup = findViewById(R.id.settings_ui_font);
        fontGroup.check(fontIds[reading.uiFont()]);
        fontGroup.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < fontIds.length; i++) {
                if (fontIds[i] == checkedId && reading.uiFont() != i) {
                    reading.saveUiFont(i);
                    applyTypographyPreview(reading);
                }
            }
        });

        TextView uiSizeLabel = findViewById(R.id.settings_ui_size_label);
        SeekBar uiSizeSeek = findViewById(R.id.settings_ui_size_seek);
        uiSizeSeek.setProgress((reading.uiTextPercent() - ReadingPrefs.MIN_UI_TEXT_PERCENT) / 5);
        updateUiSizeLabel(uiSizeLabel, reading.uiTextPercent());
        uiSizeSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int percent = ReadingPrefs.MIN_UI_TEXT_PERCENT + progress * 5;
                updateUiSizeLabel(uiSizeLabel, percent);
                if (fromUser) {
                    reading.saveUiTextPercent(percent);
                    applyTypographyPreview(reading);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        TextView readerFontLabel = findViewById(R.id.settings_reader_font_label);
        SeekBar readerFontSeek = findViewById(R.id.settings_reader_font_seek);
        readerFontSeek.setProgress(reading.fontSp() - ReadingPrefs.MIN_FONT);
        updateReaderFontLabel(readerFontLabel, reading.fontSp());
        readerFontSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int sp = ReadingPrefs.MIN_FONT + progress;
                updateReaderFontLabel(readerFontLabel, sp);
                if (fromUser) {
                    reading.saveFontSp(sp);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        TextView spacingLabel = findViewById(R.id.settings_line_spacing_label);
        SeekBar spacingSeek = findViewById(R.id.settings_line_spacing_seek);
        spacingSeek.setProgress((reading.quranLineSpacingPercent() - ReadingPrefs.MIN_QURAN_LINE_SPACING) / 5);
        updateLineSpacingLabel(spacingLabel, reading.quranLineSpacingPercent());
        spacingSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int percent = ReadingPrefs.MIN_QURAN_LINE_SPACING + progress * 5;
                updateLineSpacingLabel(spacingLabel, percent);
                if (fromUser) {
                    reading.saveQuranLineSpacingPercent(percent);
                    applyTypographyPreview(reading);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        applyTypographyPreview(reading);
    }

    private void updateUiSizeLabel(TextView label, int percent) {
        label.setText(getString(R.string.settings_ui_text_size, ArabicDigits.format(percent)));
    }

    private void updateReaderFontLabel(TextView label, int sp) {
        label.setText(getString(R.string.settings_reader_text_size, ArabicDigits.format(sp)));
    }

    private void updateLineSpacingLabel(TextView label, int percent) {
        label.setText(getString(R.string.settings_line_spacing, ArabicDigits.format(percent)));
    }

    private void applyTypographyPreview(ReadingPrefs reading) {
        UiTypography.applyTree(findViewById(android.R.id.content), this);
        TextView sample = findViewById(R.id.settings_typography_preview);
        if (sample != null) {
            sample.setLineSpacing(0f, reading.quranLineSpacingPercent() / 100f);
        }
    }

    private void updateAppThemePreview(int index) {
        ContextThemeWrapper themed = new ContextThemeWrapper(this, AppThemes.style(index));
        int accent = Themes.color(themed, R.attr.accent);
        int accentSoft = Themes.color(themed, R.attr.accentSoft);
        int primary = Themes.color(themed, R.attr.textPrimary);
        int muted = Themes.color(themed, R.attr.textMuted);
        int onAccent = Themes.color(themed, R.attr.onAccent);
        int[] surfaces = {0xFF0B2A30, 0xFF000000, 0xFF0A1D4A, 0xFF2A1209, 0xFFEAF1EC, 0xFF0A3528};
        int surface = surfaces[Math.max(0, Math.min(surfaces.length - 1, index))];
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{surface, blend(surface, accent, 0.16f)});
        background.setCornerRadius(dp(18));
        background.setStroke(dp(1), accent);
        View card = findViewById(R.id.settings_theme_preview);
        card.setBackground(background);
        ((TextView) findViewById(R.id.settings_theme_preview_title)).setTextColor(accentSoft);
        ((TextView) findViewById(R.id.settings_theme_preview_sample)).setTextColor(primary);
        TextView action = findViewById(R.id.settings_theme_preview_action);
        action.setTextColor(onAccent);
        GradientDrawable button = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{accentSoft, accent});
        button.setCornerRadius(dp(14));
        action.setBackground(button);
        ((TextView) findViewById(R.id.settings_theme_preview_note)).setTextColor(muted);
    }

    private void updatePageThemePreview(int index) {
        PageTheme theme = PageTheme.of(index);
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{theme.paper, theme.paper});
        background.setCornerRadius(dp(14));
        background.setStroke(dp(2), theme.frame);
        View card = findViewById(R.id.settings_page_preview);
        card.setBackground(background);
        ((TextView) findViewById(R.id.settings_page_preview_title)).setTextColor(theme.ring);
        ((TextView) findViewById(R.id.settings_page_preview_sample)).setTextColor(theme.ink);
    }

    private static int blend(int from, int to, float amount) {
        float inv = 1f - amount;
        int a = (int) (android.graphics.Color.alpha(from) * inv + android.graphics.Color.alpha(to) * amount);
        int r = (int) (android.graphics.Color.red(from) * inv + android.graphics.Color.red(to) * amount);
        int g = (int) (android.graphics.Color.green(from) * inv + android.graphics.Color.green(to) * amount);
        int b = (int) (android.graphics.Color.blue(from) * inv + android.graphics.Color.blue(to) * amount);
        return android.graphics.Color.argb(a, r, g, b);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // ---- آية اليوم لحالة واتساب ----

    private com.csm.mushafi.view.UiSpriteSwitch statusSwitch;
    private boolean statusSwitchSilent;
    private final androidx.activity.result.ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    enableStatus(true);
                } else {
                    Toast.makeText(this, R.string.settings_status_denied, Toast.LENGTH_LONG).show();
                    setStatusSwitchSilently(false);
                }
            });

    private void setupStatusSection() {
        final com.csm.mushafi.status.StatusPrefs prefs = new com.csm.mushafi.status.StatusPrefs(this);
        statusSwitch = findViewById(R.id.switch_status);
        final Button timeButton = findViewById(R.id.btn_status_time);
        final Runnable showTime = () -> timeButton.setText(getString(R.string.settings_status_time, statusTimeLabel(prefs.minutes())));
        showTime.run();
        setStatusSwitchSilently(prefs.enabled());
        statusSwitch.setOnCheckedChangeListener((b, on) -> {
            if (statusSwitchSilent) {
                return;
            }
            if (on && android.os.Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
            enableStatus(on);
        });
        timeButton.setOnClickListener(v -> {
            int m = prefs.minutes();
            new android.app.TimePickerDialog(this, (picker, h, min) -> {
                prefs.setMinutes(h * 60 + min);
                showTime.run();
                com.csm.mushafi.status.StatusScheduler.reschedule(this);
            }, m / 60, m % 60, false).show();
        });
    }

    private void enableStatus(boolean on) {
        new com.csm.mushafi.status.StatusPrefs(this).setEnabled(on);
        setStatusSwitchSilently(on);
        com.csm.mushafi.status.StatusScheduler.reschedule(this);
    }

    private void setStatusSwitchSilently(boolean on) {
        statusSwitchSilent = true;
        statusSwitch.setChecked(on);
        statusSwitchSilent = false;
    }

    /** مثال: «٨:٠٠ ص». */
    private String statusTimeLabel(int minutesOfDay) {
        int h = minutesOfDay / 60;
        int m = minutesOfDay % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        String mm = (m < 10 ? "\u0660" : "") + com.csm.mushafi.quran.ArabicDigits.format(m);
        String suffix = getString(h < 12 ? R.string.status_time_am : R.string.status_time_pm);
        return com.csm.mushafi.quran.ArabicDigits.format(h12) + ":" + mm + " " + suffix;
    }
}
