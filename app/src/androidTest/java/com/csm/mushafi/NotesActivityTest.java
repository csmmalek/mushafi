package com.csm.mushafi;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.csm.mushafi.notes.NoteStore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NotesActivityTest {

    private SharedPreferences preferences;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        preferences = context.getSharedPreferences("notes", Context.MODE_PRIVATE);
        preferences.edit().clear().commit();
    }

    @After
    public void tearDown() {
        preferences.edit().clear().commit();
    }

    @Test
    public void screenShowsEmptyStateAndAddAction() {
        try (ActivityScenario<NotesActivity> scenario =
                     ActivityScenario.launch(NotesActivity.class)) {
            scenario.onActivity(activity -> {
                assertNotNull(activity.findViewById(R.id.notes_list));
                assertNotNull(activity.findViewById(R.id.btn_add_note));
                assertEquals(View.VISIBLE, activity.findViewById(R.id.notes_empty).getVisibility());
            });
        }
    }

    @Test
    public void searchFiltersNotesAndShowsNoMatchState() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        NoteStore.save(context, new NoteStore.Note("search-sample", "Tafsir",
                "A reflection for the next reading", 2, 153, 1, 2));

        try (ActivityScenario<NotesActivity> scenario =
                     ActivityScenario.launch(NotesActivity.class)) {
            scenario.onActivity(activity -> {
                android.widget.EditText search = activity.findViewById(R.id.notes_search);
                search.setText("reflection");
                android.widget.LinearLayout list = activity.findViewById(R.id.notes_list);
                assertEquals(1, list.getChildCount());
                assertEquals(View.GONE, activity.findViewById(R.id.notes_empty).getVisibility());

                search.setText("no match");
                assertEquals(0, list.getChildCount());
                assertEquals(View.VISIBLE, activity.findViewById(R.id.notes_empty).getVisibility());
            });
        }
    }
}
