package com.csm.mushafi;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.csm.mushafi.data.QuranRepository;
import com.csm.mushafi.data.SurahEntity;
import com.csm.mushafi.mushaf.MushafMeta;
import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.view.Motion;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** الفهرس: السور (الرقم وعدد الآيات)، والأجزاء والأحزاب (من فهرس الصفحات المعتمد). */
public class SurahListActivity extends BaseActivity {

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_surah_list);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        RecyclerView list = findViewById(R.id.surah_list);
        list.setLayoutManager(new LinearLayoutManager(this));

        Button tabSurah = findViewById(R.id.tab_surah);
        Button tabJuz = findViewById(R.id.tab_juz);
        Button tabHizb = findViewById(R.id.tab_hizb);
        UiAssets.setStartIcon(this, tabSurah, R.drawable.ui_icon_mushaf, 18);
        UiAssets.setStartIcon(this, tabJuz, R.drawable.ui_icon_grid, 18);
        UiAssets.setStartIcon(this, tabHizb, R.drawable.ui_icon_list, 18);
        View indicator = findViewById(R.id.tab_indicator);
        indicator.post(() -> Motion.slideIndicator(indicator, tabSurah));

        io.execute(() -> {
            List<SurahEntity> surahs = new QuranRepository(getApplicationContext())
                    .dao().allSurahs();
            MushafMeta parsed = null;
            try (InputStream in = getAssets().open("mushaf-meta.json")) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                parsed = MushafMeta.parse(new String(out.toByteArray(), StandardCharsets.UTF_8));
            } catch (Exception ignored) {
                // بدون الفهرس تبقى قائمة السور فقط
            }
            final MushafMeta meta = parsed;
            main.post(() -> {
                if (isFinishing()) {
                    return;
                }
                SurahAdapter surahAdapter = new SurahAdapter(surahs, number -> {
                    Intent intent = new Intent(this, PageReaderActivity.class);
                    intent.putExtra(ReaderActivity.EXTRA_SURAH, number);
                    intent.putExtra(ReaderActivity.EXTRA_AYAH, 1);
                    startActivity(intent);
                });
                list.setAdapter(surahAdapter);
                Motion.listEntrance(list);

                boolean hasIndex = meta != null && meta.hasJuzIndex();
                tabJuz.setVisibility(hasIndex ? View.VISIBLE : View.GONE);
                tabHizb.setVisibility(hasIndex ? View.VISIBLE : View.GONE);
                tabSurah.setOnClickListener(v -> {
                    list.setAdapter(surahAdapter);
                    Motion.slideIndicator(indicator, tabSurah);
                    Motion.listEntrance(list);
                });
                if (!hasIndex) {
                    return;
                }
                tabJuz.setOnClickListener(v -> {
                    list.setAdapter(indexAdapter(meta, 30, true));
                    Motion.slideIndicator(indicator, tabJuz);
                    Motion.listEntrance(list);
                });
                tabHizb.setOnClickListener(v -> {
                    list.setAdapter(indexAdapter(meta, 60, false));
                    Motion.slideIndicator(indicator, tabHizb);
                    Motion.listEntrance(list);
                });
            });
        });
    }

    private IndexAdapter indexAdapter(MushafMeta meta, int count, boolean juz) {
        List<String[]> rows = new ArrayList<>();
        int[] pages = new int[count];
        for (int i = 1; i <= count; i++) {
            int page = juz ? meta.firstPageOfJuz(i) : meta.firstPageOfHizb(i);
            pages[i - 1] = page;
            rows.add(new String[]{
                    getString(juz ? R.string.juz_format : R.string.hizb_format, ArabicDigits.format(i)),
                    getString(R.string.index_page_format, ArabicDigits.format(page))});
        }
        return new IndexAdapter(rows, position -> {
            Intent intent = new Intent(this, PageReaderActivity.class);
            intent.putExtra(PageReaderActivity.EXTRA_PAGE, pages[position]);
            startActivity(intent);
        });
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }
}
