package com.csm.mushafi.notes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class NoteStoreTest {

    private Context context;
    private SharedPreferences preferences;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        preferences = context.getSharedPreferences("notes", Context.MODE_PRIVATE);
        preferences.edit().clear().commit();
    }

    @After
    public void tearDown() {
        preferences.edit().clear().commit();
    }

    @Test
    public void createUpdateSortAndDeleteNotes() {
        NoteStore.save(context, note("first", "Tafsir", "Reflection", 2, 255, 100, 110));
        NoteStore.save(context, note("second", "Reminder", "Read again", 0, 0, 200, 210));
        NoteStore.save(context, note("first", "Tafsir edited", "Updated reflection", 2, 255,
                300, 310));

        List<NoteStore.Note> notes = NoteStore.all(context);
        assertEquals(2, notes.size());
        assertEquals("first", notes.get(0).id);
        assertEquals("Tafsir edited", notes.get(0).title);
        assertEquals("Updated reflection", notes.get(0).body);
        assertEquals(2, notes.get(0).surah);
        assertEquals(255, notes.get(0).ayah);
        assertEquals(100L, notes.get(0).createdAt);
        assertEquals(310L, notes.get(0).updatedAt);
        assertEquals("second", notes.get(1).id);

        assertTrue(NoteStore.delete(context, "first"));
        assertFalse(NoteStore.delete(context, "missing"));
        assertEquals(1, NoteStore.all(context).size());
    }

    @Test
    public void corruptedDataIsReportedAndNeverOverwritten() {
        String corrupt = "{not-json";
        preferences.edit().putString("items", corrupt).commit();

        try {
            NoteStore.all(context);
            fail("corrupt notes should not be treated as an empty list");
        } catch (IllegalStateException expected) {
            // Keep the raw value so recovery/export remains possible.
        }
        try {
            NoteStore.save(context, note("new", "Title", "Body", 0, 0, 1, 1));
            fail("saving must not overwrite unreadable notes");
        } catch (IllegalStateException expected) {
            assertEquals(corrupt, preferences.getString("items", null));
        }
    }

    @Test
    public void rejectsInvalidAyahReference() {
        try {
            NoteStore.save(context, note("bad", "Title", "Body", 115, 1, 1, 1));
            fail("invalid surah must be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(NoteStore.all(context).isEmpty());
        }
    }

    private static NoteStore.Note note(String id, String title, String body, int surah, int ayah,
                                       long created, long updated) {
        return new NoteStore.Note(id, title, body, surah, ayah, created, updated);
    }
}
