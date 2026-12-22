package com.csm.mushafi.notes;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Local-only note storage; the preferences file is included in the user-triggered JSON backup. */
public final class NoteStore {

    private static final String PREFS = "notes";
    private static final String KEY_ITEMS = "items";
    private static final int MAX_NOTES = 200;
    private static final int MAX_TITLE_LENGTH = 120;
    private static final int MAX_BODY_LENGTH = 6000;

    private NoteStore() {
    }

    public static final class Note {
        public final String id;
        public final String title;
        public final String body;
        public final int surah;
        public final int ayah;
        public final long createdAt;
        public final long updatedAt;

        public Note(String id, String title, String body, int surah, int ayah,
                    long createdAt, long updatedAt) {
            this.id = id;
            this.title = title;
            this.body = body;
            this.surah = surah;
            this.ayah = ayah;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }
    }

    /** Returns all saved notes, newest edited first. Corrupt data is reported rather than erased. */
    public static synchronized List<Note> all(Context context) {
        String encoded = preferences(context).getString(KEY_ITEMS, "[]");
        final JSONArray array;
        try {
            array = new JSONArray(encoded);
        } catch (JSONException e) {
            throw new IllegalStateException("Saved notes are not valid JSON", e);
        }
        if (array.length() > MAX_NOTES) {
            throw new IllegalStateException("Saved notes exceed the supported limit");
        }
        List<Note> notes = new ArrayList<>(array.length());
        Set<String> ids = new HashSet<>();
        try {
            for (int i = 0; i < array.length(); i++) {
                Note note = decode(array.getJSONObject(i));
                if (!ids.add(note.id)) {
                    throw new IllegalStateException("Duplicate saved note id");
                }
                notes.add(note);
            }
        } catch (JSONException | IllegalArgumentException e) {
            throw new IllegalStateException("Saved notes contain an invalid entry", e);
        }
        Collections.sort(notes, Comparator.comparingLong((Note n) -> n.updatedAt).reversed());
        return notes;
    }

    /** Creates a note or replaces the matching id while retaining its original creation time. */
    public static synchronized void save(Context context, Note note) {
        validate(note);
        List<Note> old = all(context);
        JSONArray next = new JSONArray();
        boolean replaced = false;
        try {
            for (Note item : old) {
                if (item.id.equals(note.id)) {
                    Note updated = new Note(note.id, note.title, note.body, note.surah, note.ayah,
                            item.createdAt, Math.max(item.createdAt, note.updatedAt));
                    next.put(encode(updated));
                    replaced = true;
                } else {
                    next.put(encode(item));
                }
            }
            if (!replaced) {
                if (old.size() >= MAX_NOTES) {
                    throw new IllegalStateException("The note limit has been reached");
                }
                next.put(encode(note));
            }
        } catch (JSONException e) {
            throw new IllegalStateException("Could not encode note", e);
        }
        persist(context, next);
    }

    /** Deletes a note by id and returns whether a matching note existed. */
    public static synchronized boolean delete(Context context, String id) {
        if (id == null || id.trim().isEmpty()) {
            return false;
        }
        List<Note> old = all(context);
        JSONArray next = new JSONArray();
        boolean removed = false;
        try {
            for (Note item : old) {
                if (item.id.equals(id)) {
                    removed = true;
                } else {
                    next.put(encode(item));
                }
            }
        } catch (JSONException e) {
            throw new IllegalStateException("Could not encode notes", e);
        }
        if (removed) {
            persist(context, next);
        }
        return removed;
    }

    private static Note decode(JSONObject object) throws JSONException {
        Note note = new Note(
                object.getString("id"),
                object.optString("title", ""),
                object.getString("body"),
                object.optInt("surah", 0),
                object.optInt("ayah", 0),
                object.getLong("createdAt"),
                object.getLong("updatedAt"));
        validate(note);
        return note;
    }

    private static JSONObject encode(Note note) throws JSONException {
        return new JSONObject()
                .put("id", note.id)
                .put("title", note.title)
                .put("body", note.body)
                .put("surah", note.surah)
                .put("ayah", note.ayah)
                .put("createdAt", note.createdAt)
                .put("updatedAt", note.updatedAt);
    }

    private static void validate(Note note) {
        if (note == null || note.id == null || note.id.trim().isEmpty()) {
            throw new IllegalArgumentException("Note id is required");
        }
        if (note.title == null || note.body == null
                || (note.title.trim().isEmpty() && note.body.trim().isEmpty())) {
            throw new IllegalArgumentException("A title or note body is required");
        }
        if (note.title.length() > MAX_TITLE_LENGTH || note.body.length() > MAX_BODY_LENGTH) {
            throw new IllegalArgumentException("Note is too long");
        }
        boolean hasReference = note.surah != 0 || note.ayah != 0;
        if (hasReference && (note.surah < 1 || note.surah > 114 || note.ayah < 1 || note.ayah > 6236)) {
            throw new IllegalArgumentException("Note Quran reference is invalid");
        }
        if (note.createdAt < 0 || note.updatedAt < note.createdAt) {
            throw new IllegalArgumentException("Note timestamps are invalid");
        }
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void persist(Context context, JSONArray array) {
        if (!preferences(context).edit().putString(KEY_ITEMS, array.toString()).commit()) {
            throw new IllegalStateException("Could not save notes");
        }
    }
}
