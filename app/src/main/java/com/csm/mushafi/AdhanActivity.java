package com.csm.mushafi;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.csm.mushafi.view.Motion;
import com.csm.mushafi.prayer.AdhanCatalogue;
import com.csm.mushafi.prayer.AdhanDownloader;
import com.csm.mushafi.prayer.PrayerPrefs;
import com.csm.mushafi.quran.ArabicDigits;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** قائمة أصوات الأذان: تنزيل، استماع، اختيار عام أو للفجر، وحذف. */
public class AdhanActivity extends BaseActivity implements AdhanDownloader.Listener {
    private PrayerPrefs prefs;
    private LinearLayout body;
    private MediaPlayer preview;
    private String previewId;
    private final Map<String, String> status = new HashMap<>();
    private final Map<String, TextView> subs = new HashMap<>();
    private String filter = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_adhan);
        prefs = new PrayerPrefs(this);
        body = findViewById(R.id.adhan_body);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        ((android.widget.EditText) findViewById(R.id.adhan_search)).addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence c, int a, int b, int d) {
            }

            @Override
            public void onTextChanged(CharSequence c, int a, int b, int d) {
                filter = c.toString().trim();
                render();
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    @Override
    protected void onPause() {
        stopPreview();
        super.onPause();
    }

    private int attr(int a) {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(a, tv, true);
        return tv.data;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private Button chip(String s, android.view.View.OnClickListener l) {
        Button b = new Button(this, null, 0, R.style.ChipButton);
        b.setText(s);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    private void render() {
        body.removeAllViews();
        subs.clear();
        List<AdhanCatalogue.Entry> all = AdhanCatalogue.load(this);
        int primary = attr(R.attr.textPrimary);
        int muted = attr(R.attr.textMuted);
        TextView note = new TextView(this);
        note.setText(R.string.adhan_licence_note);
        note.setTextSize(12);
        note.setTextColor(muted);
        body.addView(note);
        for (AdhanCatalogue.Entry e : all) {
            if (!filter.isEmpty() && !e.name.contains(filter)) {
                continue;
            }
            boolean have = AdhanCatalogue.isDownloaded(this, e);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_row);
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = dp(10);
            card.setLayoutParams(clp);

            TextView name = new TextView(this);
            name.setText(e.name + (e.fajr ? "  ·  " + getString(R.string.adhan_as_fajr) : ""));
            name.setTextSize(17);
            name.setTextColor(primary);
            name.setGravity(Gravity.START);
            card.addView(name);

            String st = status.get(e.id);
            TextView sub = new TextView(this);
            sub.setTextSize(12);
            sub.setTextColor(muted);
            String sel = e.id.equals(prefs.adhanId()) ? getString(R.string.adhan_selected) + " " : "";
            String selF = e.id.equals(prefs.adhanFajrId()) ? getString(R.string.adhan_selected_fajr) + " " : "";
            sub.setText(st != null ? st : (sel + selF + getString(R.string.adhan_size_format,
                    ArabicDigits.format(Math.max(1, Math.round(e.bytes / 1048576f * 10) / 10)))));
            card.addView(sub);
            subs.put(e.id, sub);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            if (AdhanDownloader.isRunning(e.id)) {
                // التقدم يظهر في السطر الفرعي
            } else if (!have) {
                actions.addView(chip(getString(R.string.adhan_download), v -> {
                    status.put(e.id, getString(R.string.adhan_downloading_format, ArabicDigits.format(0)));
                    AdhanDownloader.download(getApplicationContext(), e, this);
                    render();
                }));
            } else {
                actions.addView(chip(e.id.equals(previewId) ? getString(R.string.adhan_pause)
                        : getString(R.string.adhan_play), v -> togglePreview(e)));
                actions.addView(chip(getString(R.string.adhan_use), v -> {
                    prefs.setAdhan(e.id);
                    render();
                }));
                actions.addView(chip(getString(R.string.adhan_as_fajr), v -> {
                    prefs.setAdhanFajr(e.id);
                    render();
                }));
                actions.addView(chip(getString(R.string.adhan_delete), v -> {
                    stopPreview();
                    //noinspection ResultOfMethodCallIgnored
                    AdhanCatalogue.file(this, e).delete();
                    if (e.id.equals(prefs.adhanId())) {
                        prefs.setAdhan("");
                    }
                    if (e.id.equals(prefs.adhanFajrId())) {
                        prefs.setAdhanFajr("");
                    }
                    status.remove(e.id);
                    render();
                }));
            }
            card.addView(actions);
            body.addView(card);
        }
        Motion.attachPress(body);
    }

    private void togglePreview(AdhanCatalogue.Entry e) {
        boolean same = e.id.equals(previewId);
        stopPreview();
        if (same) {
            render();
            return;
        }
        try {
            preview = new MediaPlayer();
            preview.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            preview.setDataSource(AdhanCatalogue.file(this, e).getAbsolutePath());
            preview.setOnCompletionListener(mp -> {
                stopPreview();
                render();
            });
            preview.setOnPreparedListener(MediaPlayer::start);
            preview.prepareAsync();
            previewId = e.id;
        } catch (Exception ex) {
            stopPreview();
        }
        render();
    }

    private void stopPreview() {
        if (preview != null) {
            try {
                preview.release();
            } catch (RuntimeException ignored) {
            }
            preview = null;
        }
        previewId = null;
    }

    @Override
    public void onProgress(String id, int percent) {
        String t = getString(R.string.adhan_downloading_format, ArabicDigits.format(percent));
        status.put(id, t);
        TextView tv = subs.get(id);
        if (tv != null) {
            tv.setText(t);
        }
    }

    @Override
    public void onDone(String id) {
        status.remove(id);
        AdhanCatalogue.Entry e = AdhanCatalogue.find(this, id);
        if (e != null && prefs.adhanId().isEmpty()) {
            prefs.setAdhan(id);
        }
        if (!isFinishing() && !isDestroyed()) {
            render();
        }
    }

    @Override
    public void onError(String id, String reason) {
        status.put(id, getString(R.string.adhan_error_format, reason));
        if (!isFinishing() && !isDestroyed()) {
            render();
        }
    }
}
