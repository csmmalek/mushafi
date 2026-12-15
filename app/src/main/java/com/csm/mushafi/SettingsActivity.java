package com.csm.mushafi;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;

import com.csm.mushafi.data.AppDatabase;
import com.csm.mushafi.data.DownloadDao;
import com.csm.mushafi.data.DownloadEntity;
import com.csm.mushafi.quran.ArabicDigits;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** الإعدادات: المصادر والحقوق، والتخزين، وسياسة الخصوصية. */
public class SettingsActivity extends BaseActivity {
    private final androidx.activity.result.ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri == null) {
                    return;
                }
                try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                    out.write(com.csm.mushafi.backup.BackupManager.export(this).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    Toast.makeText(this, R.string.backup_exported, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(this, R.string.backup_failed, Toast.LENGTH_LONG).show();
                }
            });
    private final androidx.activity.result.ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) {
                    return;
                }
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    int n = com.csm.mushafi.backup.BackupManager.restore(this, json);
                    Toast.makeText(this, getString(R.string.backup_restored, n), Toast.LENGTH_LONG).show();
                    finishAffinity();
                    startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                } catch (Exception e) {
                    Toast.makeText(this, R.string.backup_invalid, Toast.LENGTH_LONG).show();
                }
            });


    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView storage;
    private Button clear;
    private DownloadDao dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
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
        int[] appIds = {R.id.app_theme_0, R.id.app_theme_1, R.id.app_theme_2, R.id.app_theme_3, R.id.app_theme_4, R.id.app_theme_5};
        RadioGroup appGroup = findViewById(R.id.settings_app_theme);
        appGroup.check(appIds[reading.appTheme()]);
        appGroup.setOnCheckedChangeListener((g, checkedId) -> {
            for (int i = 0; i < appIds.length; i++) {
                if (appIds[i] == checkedId && reading.appTheme() != i) {
                    reading.saveAppTheme(i);
                    recreate();
                }
            }
        });
        int[] themeIds = {R.id.theme_0, R.id.theme_1, R.id.theme_2, R.id.theme_3};
        RadioGroup group = findViewById(R.id.settings_page_theme);
        group.check(themeIds[Math.max(0, Math.min(themeIds.length - 1, reading.pageTheme()))]);
        group.setOnCheckedChangeListener((g, id) -> {
            for (int i = 0; i < themeIds.length; i++) {
                if (themeIds[i] == id) {
                    reading.savePageTheme(i);
                }
            }
        });
        TextView fontLabel = findViewById(R.id.settings_font_label);
        SeekBar fontSeek = findViewById(R.id.settings_font_seek);
        fontSeek.setProgress((reading.pageFontPercent() - 60) / 5);
        fontLabel.setText(getString(R.string.settings_font_size, com.csm.mushafi.quran.ArabicDigits.format(reading.pageFontPercent())));
        fontSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int percent = 60 + progress * 5;
                fontLabel.setText(getString(R.string.settings_font_size, com.csm.mushafi.quran.ArabicDigits.format(percent)));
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
                com.csm.mushafi.quran.ArabicDigits.format(com.csm.mushafi.stats.DailyGoal.get(this))));
        showGoal.run();
        findViewById(R.id.goal_plus).setOnClickListener(v -> {
            com.csm.mushafi.stats.DailyGoal.set(this, com.csm.mushafi.stats.DailyGoal.get(this) + 1);
            showGoal.run();
        });
        findViewById(R.id.goal_minus).setOnClickListener(v -> {
            com.csm.mushafi.stats.DailyGoal.set(this, com.csm.mushafi.stats.DailyGoal.get(this) - 1);
            showGoal.run();
        });
        SwitchCompat wifiSwitch = findViewById(R.id.switch_wifi_only);
        wifiSwitch.setChecked(com.csm.mushafi.download.DownloadScheduler.wifiOnly(this));
        wifiSwitch.setOnCheckedChangeListener((b, on) -> com.csm.mushafi.download.DownloadScheduler.setWifiOnly(this, on));
        SwitchCompat soundSwitch = findViewById(R.id.switch_page_sound);
        soundSwitch.setChecked(reading.pageSound());
        soundSwitch.setOnCheckedChangeListener((b, on) -> reading.savePageSound(on));
        SwitchCompat exactSwitch = findViewById(R.id.switch_exact);
        exactSwitch.setChecked(reading.exactLayout());
        exactSwitch.setOnCheckedChangeListener((b, on) -> reading.saveExactLayout(on));
        SwitchCompat kashida = findViewById(R.id.switch_kashida);
        kashida.setChecked(reading.kashida());
        kashida.setOnCheckedChangeListener((b, on) -> reading.saveKashida(on));
        SwitchCompat keep = findViewById(R.id.switch_keep_screen);
        keep.setChecked(reading.keepScreenOn());
        keep.setOnCheckedChangeListener((b, on) -> reading.saveKeepScreenOn(on));
        SwitchCompat muq = findViewById(R.id.switch_muqattaat);
        muq.setChecked(reading.muqattaatUthmani());
        muq.setOnCheckedChangeListener((b, on) -> reading.saveMuqattaatUthmani(on));
        setupStatusSection();
    }

    // ---- آية اليوم لحالة واتساب ----

    private SwitchCompat statusSwitch;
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
