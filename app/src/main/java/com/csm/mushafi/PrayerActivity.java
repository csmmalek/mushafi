package com.csm.mushafi;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import com.csm.mushafi.prayer.PrayerDnd;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.appcompat.widget.SwitchCompat;
import android.widget.TextView;
import android.widget.Toast;

import com.csm.mushafi.view.Motion;
import com.csm.mushafi.prayer.AdhanCatalogue;
import com.csm.mushafi.prayer.CityList;
import com.csm.mushafi.prayer.Notifier;
import com.csm.mushafi.prayer.PrayerPrefs;
import com.csm.mushafi.prayer.PrayerScheduler;
import com.csm.mushafi.prayer.PrayerTimes;
import com.csm.mushafi.quran.ArabicDigits;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** أوقات الصلاة والتنبيهات والتذكيرات والأدعية العائمة. */
public class PrayerActivity extends BaseActivity {
    private static final int REQ_LOC = 71;
    private static final int REQ_NOTIF = 72;
    private static final int REQ_AUDIO = 73;
    private static final int[] MINUTES = {0, 15, 30, 60, 120, 240};

    private PrayerPrefs prefs;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prayer);
        prefs = new PrayerPrefs(this);
        body = findViewById(R.id.prayer_body);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        Notifier.ensureChannels(this);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private int attr(int a) {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(a, tv, true);
        return tv.data;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        t.setLayoutParams(lp);
        return t;
    }

    private Button chip(String s, View.OnClickListener l) {
        Button b = new Button(this, null, 0, R.style.ChipButton);
        b.setText(s);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private TextView section(String s) {
        TextView t = text(s, 16, attr(R.attr.accent), true);
        ((LinearLayout.LayoutParams) t.getLayoutParams()).topMargin = dp(22);
        return t;
    }

    private String fmt(long t) {
        SimpleDateFormat f = new SimpleDateFormat("h:mm", new Locale("ar"));
        f.setTimeZone(TimeZone.getDefault());
        String s = f.format(new Date(t));
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return s + " " + getString(c.get(Calendar.HOUR_OF_DAY) < 12 ? R.string.prayer_am : R.string.prayer_pm);
    }

    private String every(int m) {
        if (m <= 0) {
            return getString(R.string.prayer_off);
        }
        String unit = m % 60 == 0 ? ArabicDigits.format(m / 60) + " " + getString(R.string.prayer_hours)
                : ArabicDigits.format(m) + " " + getString(R.string.prayer_minutes);
        return getString(R.string.prayer_every_format, unit);
    }

    private void render() {
        body.removeAllViews();
        int primary = attr(R.attr.textPrimary);
        int muted = attr(R.attr.textMuted);

        if (!prefs.hasLocation()) {
            body.addView(text(getString(R.string.prayer_no_location), 16, primary, true));
        } else {
            long now = System.currentTimeMillis();
            long[] next = PrayerScheduler.next(prefs, now, false);
            if (next != null) {
                body.addView(text(getString(R.string.prayer_next_format,
                        Notifier.prayerName(this, (int) next[0]), fmt(next[1])), 18, primary, true));
            }
            Calendar c = Calendar.getInstance();
            long[] t = PrayerScheduler.timesFor(prefs, c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                    c.get(Calendar.DAY_OF_MONTH));
            if (t != null) {
                for (int i = 0; i < PrayerTimes.COUNT; i++) {
                    body.addView(prayerRow(i, t[i], primary, muted));
                }
            }
            body.addView(text(getString(R.string.prayer_hint_stale), 12, muted, false));
        }

        body.addView(chip(prefs.city().isEmpty() ? getString(R.string.prayer_pick_city)
                : getString(R.string.prayer_city_format, prefs.city()), v -> pickCountry()));
        body.addView(chip(getString(R.string.prayer_locate), v -> locate()));
        if (prefs.hasLocation() && prefs.city().isEmpty()) {
            body.addView(text(getString(R.string.prayer_gps_note), 12, muted, false));
        }
        body.addView(text(getString(R.string.prayer_tap_to_adjust), 12, muted, false));

        body.addView(section(getString(R.string.prayer_method)));
        String[] methods = getResources().getStringArray(R.array.prayer_methods);
        body.addView(chip(methods[Math.min(prefs.methodIndex(), methods.length - 1)], v ->
                new AlertDialog.Builder(this).setItems(methods, (d, w) -> {
                    prefs.setMethod(w);
                    changed();
                }).show()));
        body.addView(chip(getString(R.string.prayer_asr) + ": " + getString(prefs.asrFactor() == 2
                ? R.string.prayer_asr_hanafi : R.string.prayer_asr_jumhur), v -> {
            prefs.setAsrFactor(prefs.asrFactor() == 2 ? 1 : 2);
            changed();
        }));

        body.addView(section(getString(R.string.prayer_adhan_pick)));
        AdhanCatalogue.Entry sel = AdhanCatalogue.find(this, prefs.adhanId());
        body.addView(chip(sel != null && AdhanCatalogue.isDownloaded(this, sel) ? sel.name
                : getString(R.string.prayer_adhan_none), v -> startActivity(new Intent(this, AdhanActivity.class))));

        SwitchCompat dnd = new SwitchCompat(this);
        dnd.setText(R.string.prayer_dnd);
        dnd.setTextColor(primary);
        dnd.setTextSize(15);
        dnd.setChecked(prefs.dndOn() && PrayerDnd.hasAccess(this));
        dnd.setOnCheckedChangeListener((b, on) -> {
            if (on && !PrayerDnd.hasAccess(this)) {
                b.setChecked(false);
                Toast.makeText(this, R.string.prayer_dnd_allow, Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                return;
            }
            prefs.setDnd(on);
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(12);
        dnd.setLayoutParams(dlp);
        body.addView(dnd);
        body.addView(chip(getString(R.string.prayer_dnd_minutes, ArabicDigits.format(prefs.dndMinutes())), v -> {
            int[] mins = {10, 20, 30, 45};
            String[] labels = new String[mins.length];
            for (int i = 0; i < mins.length; i++) {
                labels[i] = getString(R.string.prayer_dnd_minutes, ArabicDigits.format(mins[i]));
            }
            new AlertDialog.Builder(this).setItems(labels, (d, w) -> {
                prefs.setDndMinutes(mins[w]);
                render();
            }).show();
        }));

        body.addView(section(getString(R.string.prayer_reminders)));
        body.addView(chip(getString(R.string.prayer_salawat) + ": " + every(prefs.salawatMinutes()), v ->
                pickInterval(true)));
        SwitchCompat voice = new SwitchCompat(this);
        voice.setText(R.string.prayer_salawat_voice);
        voice.setTextColor(primary);
        voice.setTextSize(15);
        voice.setChecked(prefs.salawatVoice());
        voice.setOnCheckedChangeListener((b, on) -> prefs.setSalawatVoice(on));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(10);
        voice.setLayoutParams(vlp);
        body.addView(voice);
        body.addView(chip(getString(R.string.prayer_salawat_voice_test), v -> {
            String full = com.csm.mushafi.prayer.DuaPicker.salawatText(this);
            if (full != null) {
                try {
                    startForegroundService(new Intent(this, com.csm.mushafi.prayer.SalawatVoiceService.class)
                            .putExtra("text", com.csm.mushafi.prayer.DuaPicker.shortSalawat(full)));
                } catch (RuntimeException ignored) {
                }
            }
        }));
        File custom = com.csm.mushafi.prayer.SalawatVoiceService.customFile(this);
        body.addView(chip(custom.isFile() ? getString(R.string.prayer_voice_remove) : getString(R.string.prayer_voice_pick), v -> {
            if (custom.isFile()) {
                //noinspection ResultOfMethodCallIgnored
                custom.delete();
                render();
            } else {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*");
                startActivityForResult(i, REQ_AUDIO);
            }
        }));
        body.addView(text(getString(R.string.prayer_voice_note), 12, muted, false));
        body.addView(chip(getString(R.string.prayer_dua_float) + ": " + every(prefs.duaMinutes()), v ->
                pickInterval(false)));
        if (!Settings.canDrawOverlays(this)) {
            body.addView(text(getString(R.string.prayer_overlay_perm), 13, muted, false));
            body.addView(chip(getString(R.string.prayer_overlay_grant), v -> startActivity(new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        }
        body.addView(text(getString(R.string.prayer_quiet_note), 12, muted, false));
        if (!PrayerScheduler.canExact(this)) {
            body.addView(text(getString(R.string.prayer_exact_note), 13, muted, false));
            body.addView(chip(getString(R.string.prayer_exact_grant), v -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName())));
                }
            }));
        }
        if (!Notifier.canPost(this)) {
            body.addView(text(getString(R.string.prayer_notif_denied), 13, muted, false));
        }
        Motion.attachPress(body);
    }

    private View prayerRow(int i, long time, int primary, int muted) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        TextView name = new TextView(this);
        name.setText(Notifier.prayerName(this, i));
        name.setTextSize(18);
        name.setTextColor(primary);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tm = new TextView(this);
        tm.setText(fmt(time));
        tm.setTextSize(18);
        tm.setTextColor(primary);
        tm.setPadding(dp(12), 0, dp(12), 0);
        SwitchCompat sw = new SwitchCompat(this);
        sw.setChecked(prefs.alertOn(i));
        sw.setContentDescription(getString(R.string.prayer_alerts) + " " + Notifier.prayerName(this, i));
        sw.setOnCheckedChangeListener((b, on) -> {
            prefs.setAlert(i, on);
            PrayerScheduler.schedulePrayer(this);
        });
        int off = prefs.offset(i);
        if (off != 0) {
            tm.setText(fmt(time) + "  (" + (off > 0 ? "+" : "−") + ArabicDigits.format(Math.abs(off)) + ")");
        }
        row.addView(name);
        row.addView(tm);
        row.addView(sw);
        row.setClickable(true);
        row.setOnClickListener(v -> adjust(i));
        return row;
    }

    private void changed() {
        PrayerScheduler.rescheduleAll(this);
        render();
    }

    private void pickInterval(boolean salawat) {
        String[] labels = new String[MINUTES.length];
        for (int i = 0; i < MINUTES.length; i++) {
            labels[i] = every(MINUTES[i]);
        }
        new AlertDialog.Builder(this).setItems(labels, (d, w) -> {
            if (salawat) {
                prefs.setSalawatMinutes(MINUTES[w]);
            } else {
                prefs.setDuaMinutes(MINUTES[w]);
                if (MINUTES[w] > 0 && !Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, R.string.prayer_overlay_perm, Toast.LENGTH_LONG).show();
                }
            }
            changed();
        }).show();
    }

    private void pickCountry() {
        java.util.List<CityList.Country> all = CityList.load(this);
        String[] names = new String[all.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = all.get(i).name;
        }
        new AlertDialog.Builder(this).setTitle(R.string.prayer_pick_country).setItems(names, (d, w) -> pickCity(all.get(w))).show();
    }

    private void pickCity(CityList.Country country) {
        String[] names = new String[country.cities.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = country.cities.get(i).name;
        }
        new AlertDialog.Builder(this).setTitle(country.name).setItems(names, (d, w) -> {
            CityList.City c = country.cities.get(w);
            prefs.setLocation(c.lat, c.lon);
            prefs.setCity(c.name);
            changed();
        }).show();
    }

    /** تعديل يدوي لوقت صلاة بالدقائق (-60…+60). */
    private void adjust(int prayer) {
        android.widget.NumberPicker np = new android.widget.NumberPicker(this);
        np.setMinValue(0);
        np.setMaxValue(120);
        String[] labels = new String[121];
        for (int i = 0; i <= 120; i++) {
            int v = i - 60;
            labels[i] = (v > 0 ? "+" : v < 0 ? "−" : "") + ArabicDigits.format(Math.abs(v)) + " " + getString(R.string.prayer_minutes);
        }
        np.setDisplayedValues(labels);
        np.setValue(prefs.offset(prayer) + 60);
        np.setWrapSelectorWheel(false);
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER);
        box.addView(np);
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.prayer_adjust_title, Notifier.prayerName(this, prayer)))
                .setView(box)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    prefs.setOffset(prayer, np.getValue() - 60);
                    changed();
                })
                .setNeutralButton(R.string.prayer_adjust_reset, (d, w) -> {
                    prefs.setOffset(prayer, 0);
                    changed();
                })
                .setNegativeButton(R.string.btn_cancel, null).show();
    }

    private void locate() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
            return;
        }
        Toast.makeText(this, R.string.prayer_locating, Toast.LENGTH_SHORT).show();
        LocationManager lm = getSystemService(LocationManager.class);
        Location best = null;
        try {
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) {
                    best = l;
                }
            }
        } catch (SecurityException ignored) {
        }
        if (best != null) {
            useLocation(best);
            return;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                String provider = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                        ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
                lm.getCurrentLocation(provider, null, getMainExecutor(), l -> {
                    if (l != null) {
                        useLocation(l);
                    } else {
                        Toast.makeText(this, R.string.prayer_locate_fail, Toast.LENGTH_LONG).show();
                    }
                });
                return;
            } catch (RuntimeException ignored) {
            }
        }
        Toast.makeText(this, R.string.prayer_locate_fail, Toast.LENGTH_LONG).show();
    }

    private void useLocation(Location l) {
        prefs.setLocation(l.getLatitude(), l.getLongitude());
        prefs.setCity("");
        changed();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == REQ_LOC && res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) {
            locate();
        } else if (code == REQ_NOTIF) {
            render();
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == REQ_AUDIO && result == RESULT_OK && data != null && data.getData() != null) {
            try (java.io.InputStream in = getContentResolver().openInputStream(data.getData());
                 java.io.FileOutputStream out = new java.io.FileOutputStream(com.csm.mushafi.prayer.SalawatVoiceService.customFile(this))) {
                byte[] buf = new byte[16384];
                int n;
                long total = 0;
                while (in != null && (n = in.read(buf)) > 0) {
                    total += n;
                    if (total > 8L * 1024 * 1024) {
                        throw new java.io.IOException("too large");
                    }
                    out.write(buf, 0, n);
                }
            } catch (Exception e) {
                //noinspection ResultOfMethodCallIgnored
                com.csm.mushafi.prayer.SalawatVoiceService.customFile(this).delete();
                Toast.makeText(this, R.string.prayer_voice_failed, Toast.LENGTH_LONG).show();
            }
            render();
        }
    }
}
