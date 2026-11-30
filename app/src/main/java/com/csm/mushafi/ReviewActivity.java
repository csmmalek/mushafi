package com.csm.mushafi;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.quran.ReviewScheduler.Card;

import java.util.ArrayList;
import java.util.List;

/** مراجعة اليوم: الآيات التي حان موعد مراجعتها، والنقر يفتحها في المصحف. */
public class ReviewActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        ReviewStore store = new ReviewStore(this);
        List<Card> due = store.due();
        ((TextView) findViewById(R.id.review_stats)).setText(getString(R.string.review_stats,
                ArabicDigits.format(due.size()), ArabicDigits.format(store.mastered()),
                ArabicDigits.format(store.total())));
        findViewById(R.id.review_empty).setVisibility(due.isEmpty() ? View.VISIBLE : View.GONE);
        TextView empty = findViewById(R.id.review_empty);
        empty.setText(store.total() == 0 ? R.string.review_none_yet : R.string.review_all_done);

        List<String[]> rows = new ArrayList<>();
        for (Card c : due) {
            rows.add(new String[]{
                    getString(R.string.review_row_title, SurahNames.name(this, c.surah), ArabicDigits.format(c.ayah)),
                    getString(R.string.review_box, ArabicDigits.format(c.box + 1))});
        }
        RecyclerView list = findViewById(R.id.review_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(new IndexAdapter(rows, position -> {
            Card c = due.get(position);
            Intent intent = new Intent(this, PageReaderActivity.class);
            intent.putExtra(ReaderActivity.EXTRA_SURAH, c.surah);
            intent.putExtra(ReaderActivity.EXTRA_AYAH, c.ayah);
            startActivity(intent);
        }));
    }
}
