package com.csm.mushafi;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.csm.mushafi.notes.NoteStore;
import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.view.Motion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Offline personal notes, optionally linked to a selected Quran ayah. */
public class NotesActivity extends BaseActivity {

    public static final String EXTRA_CREATE = "com.csm.mushafi.notes.CREATE";

    private LinearLayout notesList;
    private View emptyState;
    private ImageView emptyIcon;
    private TextView emptyText;
    private TextView notesCount;
    private EditText searchInput;
    private final List<NoteStore.Note> cachedNotes = new ArrayList<>();
    private String searchQuery = "";
    private boolean notesReadFailed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);
        notesList = findViewById(R.id.notes_list);
        emptyState = findViewById(R.id.notes_empty);
        emptyIcon = findViewById(R.id.notes_empty_icon);
        emptyText = findViewById(R.id.notes_empty_text);
        notesCount = findViewById(R.id.notes_count);
        searchInput = findViewById(R.id.notes_search);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        Button add = findViewById(R.id.btn_add_note);
        UiAssets.setStartIcon(this, add, R.drawable.ui_icon_qalam, 18);
        add.setOnClickListener(v -> {
            if (searchInput.length() > 0) {
                searchInput.setText("");
            }
            showEditor(null, 0, 0);
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim();
                renderNotes();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        searchInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }
            InputMethodManager keyboard = (InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE);
            if (keyboard != null) {
                keyboard.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
            }
            searchInput.clearFocus();
            return true;
        });
        loadNotes();

        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_CREATE, false)) {
            int surah = getIntent().getIntExtra(ReaderActivity.EXTRA_SURAH, 0);
            int ayah = getIntent().getIntExtra(ReaderActivity.EXTRA_AYAH, 0);
            showEditor(null, surah, ayah);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    private void loadNotes() {
        try {
            cachedNotes.clear();
            cachedNotes.addAll(NoteStore.all(this));
            notesReadFailed = false;
        } catch (IllegalStateException e) {
            cachedNotes.clear();
            notesReadFailed = true;
            Toast.makeText(this, R.string.notes_read_error, Toast.LENGTH_LONG).show();
        }
        renderNotes();
    }

    private void renderNotes() {
        notesList.removeAllViews();
        if (notesReadFailed) {
            notesCount.setText(getString(R.string.notes_count_format, ArabicDigits.format(0)));
            emptyText.setText(R.string.notes_read_error);
            emptyIcon.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        List<NoteStore.Note> visible = new ArrayList<>();
        for (NoteStore.Note note : cachedNotes) {
            if (matchesQuery(note)) {
                visible.add(note);
            }
        }
        notesCount.setText(getString(R.string.notes_count_format,
                ArabicDigits.format(visible.size())));
        emptyState.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
        if (visible.isEmpty()) {
            boolean searching = !searchQuery.isEmpty();
            emptyText.setText(searching ? R.string.notes_search_empty : R.string.notes_empty);
            emptyIcon.setVisibility(searching ? View.GONE : View.VISIBLE);
            return;
        }
        for (NoteStore.Note note : visible) {
            notesList.addView(noteCard(note), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private boolean matchesQuery(NoteStore.Note note) {
        if (searchQuery.isEmpty()) {
            return true;
        }
        StringBuilder searchable = new StringBuilder(note.title == null ? "" : note.title)
                .append(' ').append(note.body == null ? "" : note.body);
        if (note.surah > 0 && note.ayah > 0) {
            searchable.append(' ').append(SurahNames.name(this, note.surah))
                    .append(' ').append(ArabicDigits.format(note.ayah));
        }
        String normalized = searchable.toString().toLowerCase(Locale.ROOT)
                .replace('\u0640', ' ').replace('\u064B', ' ').replace('\u064C', ' ')
                .replace('\u064D', ' ').replace('\u064E', ' ').replace('\u064F', ' ')
                .replace('\u0650', ' ').replace('\u0651', ' ').replace('\u0652', ' ')
                .replaceAll("\\s+", " ").trim();
        String query = searchQuery.toLowerCase(Locale.ROOT)
                .replace('\u0640', ' ').replace('\u064B', ' ').replace('\u064C', ' ')
                .replace('\u064D', ' ').replace('\u064E', ' ').replace('\u064F', ' ')
                .replace('\u0650', ' ').replace('\u0651', ' ').replace('\u0652', ' ')
                .replaceAll("\\s+", " ").trim();
        return normalized.contains(query);
    }

    private View noteCard(NoteStore.Note note) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_panel);
        card.setPadding(dp(16), dp(14), dp(16), dp(12));
        card.setElevation(dp(2));
        card.setClickable(true);
        card.setFocusable(true);
        card.setTag(R.id.motion_press, Boolean.TRUE);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(12);
        card.setLayoutParams(cardLp);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setOrientation(LinearLayout.HORIZONTAL);
        ImageView marker = new ImageView(this);
        marker.setImageResource(R.drawable.ui_icon_qalam);
        marker.setContentDescription(null);
        marker.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        heading.addView(marker, new LinearLayout.LayoutParams(dp(24), dp(24)));

        TextView title = new TextView(this);
        title.setText(TextUtils.isEmpty(note.title) ? getString(R.string.notes_untitled) : note.title);
        title.setTextColor(attr(R.attr.accent));
        title.setTextSize(17);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMarginStart(dp(9));
        heading.addView(title, titleLp);
        card.addView(heading);

        TextView body = new TextView(this);
        body.setText(note.body);
        body.setTextColor(attr(R.attr.textPrimary));
        body.setTextSize(15);
        body.setLineSpacing(dp(2), 1f);
        body.setMaxLines(5);
        body.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyLp.topMargin = dp(8);
        card.addView(body, bodyLp);

        if (note.surah > 0 && note.ayah > 0) {
            TextView reference = new TextView(this);
            reference.setText(getString(R.string.notes_reference,
                    SurahNames.name(this, note.surah), ArabicDigits.format(note.ayah)));
            reference.setTextColor(attr(R.attr.textMuted));
            reference.setTextSize(12);
            reference.setMaxLines(1);
            reference.setEllipsize(TextUtils.TruncateAt.END);
            reference.setGravity(Gravity.CENTER_VERTICAL);
            reference.setBackgroundResource(R.drawable.bg_chip);
            reference.setPadding(dp(10), dp(5), dp(10), dp(5));
            LinearLayout.LayoutParams referenceLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            referenceLp.topMargin = dp(10);
            card.addView(reference, referenceLp);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button edit = actionButton(R.string.notes_edit);
        Button delete = actionButton(R.string.notes_delete);
        actions.addView(edit, new LinearLayout.LayoutParams(0, dp(44), 1f));
        LinearLayout.LayoutParams deleteLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        deleteLp.setMarginStart(dp(8));
        actions.addView(delete, deleteLp);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(12);
        card.addView(actions, actionsLp);

        View.OnClickListener open = v -> showEditor(note, note.surah, note.ayah);
        card.setOnClickListener(open);
        edit.setOnClickListener(open);
        delete.setOnClickListener(v -> confirmDelete(note));
        UiTypography.applyTree(card, this);
        Motion.attachPress(card);
        return card;
    }

    private Button actionButton(int label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(attr(R.attr.textPrimary));
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setMinHeight(dp(44));
        button.setBackgroundResource(R.drawable.bg_chip);
        button.setPadding(dp(12), 0, dp(12), 0);
        return button;
    }

    private void showEditor(NoteStore.Note existing, int requestedSurah, int requestedAyah) {
        int surah = existing == null ? requestedSurah : existing.surah;
        int ayah = existing == null ? requestedAyah : existing.ayah;
        if (surah < 1 || surah > 114 || ayah < 1 || ayah > 6236) {
            surah = 0;
            ayah = 0;
        }
        final int referenceSurah = surah;
        final int referenceAyah = ayah;

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);

        EditText title = new EditText(this);
        title.setSingleLine(true);
        title.setHint(R.string.notes_title_hint);
        title.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
        title.setText(existing == null ? "" : existing.title);
        form.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        EditText body = new EditText(this);
        body.setHint(R.string.notes_body_hint);
        body.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        body.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6000)});
        body.setGravity(Gravity.TOP | Gravity.START);
        body.setMinLines(4);
        body.setMaxLines(9);
        body.setText(existing == null ? "" : existing.body);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyLp.topMargin = dp(8);
        form.addView(body, bodyLp);

        if (surah > 0 && ayah > 0) {
            TextView reference = new TextView(this);
            reference.setText(getString(R.string.notes_reference,
                    SurahNames.name(this, surah), ArabicDigits.format(ayah)));
            reference.setTextColor(attr(R.attr.textMuted));
            reference.setTextSize(13);
            reference.setBackgroundResource(R.drawable.bg_chip);
            reference.setPadding(dp(10), dp(5), dp(10), dp(5));
            LinearLayout.LayoutParams referenceLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            referenceLp.topMargin = dp(10);
            form.addView(reference, referenceLp);
        }

        UiTypography.applyTree(form, this);
        android.widget.ScrollView editorScroll = new android.widget.ScrollView(this);
        editorScroll.setFillViewport(true);
        editorScroll.addView(form);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(existing == null ? R.string.notes_add : R.string.notes_edit)
                .setView(editorScroll)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.notes_save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String titleValue = title.getText().toString().trim();
                    String bodyValue = body.getText().toString().trim();
                    if (titleValue.isEmpty() && bodyValue.isEmpty()) {
                        body.setError(getString(R.string.notes_required));
                        return;
                    }
                    long now = System.currentTimeMillis();
                    String id = existing == null ? UUID.randomUUID().toString() : existing.id;
                    long created = existing == null ? now : existing.createdAt;
                    NoteStore.Note note = new NoteStore.Note(id, titleValue, bodyValue,
                            referenceSurah, referenceAyah, created, Math.max(created, now));
                    try {
                        NoteStore.save(this, note);
                        loadNotes();
                        Toast.makeText(this, R.string.notes_saved, Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    } catch (IllegalArgumentException | IllegalStateException e) {
                        Toast.makeText(this, R.string.notes_save_error, Toast.LENGTH_LONG).show();
                    }
                }));
        dialog.show();
    }

    private void confirmDelete(NoteStore.Note note) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.notes_delete)
                .setMessage(R.string.notes_delete_confirm)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.notes_delete, (dialog, which) -> {
                    try {
                        NoteStore.delete(this, note.id);
                        loadNotes();
                        Toast.makeText(this, R.string.notes_deleted, Toast.LENGTH_SHORT).show();
                    } catch (IllegalStateException e) {
                        Toast.makeText(this, R.string.notes_save_error, Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int attr(int attribute) {
        android.util.TypedValue value = new android.util.TypedValue();
        getTheme().resolveAttribute(attribute, value, true);
        return value.data;
    }
}
