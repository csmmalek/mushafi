package com.csm.mushafi.backup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.csm.mushafi.data.BookmarkEntity;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class BackupCodecTest {

    @Test
    public void bookmarkRoundTripDoesNotExportLocalDatabaseId() throws Exception {
        BookmarkEntity source = new BookmarkEntity(2, 255, "مراجعة", 1_765_000_000_000L);
        source.id = 42;

        JSONArray encoded = BackupManager.encodeBookmarks(Collections.singletonList(source));
        JSONObject item = encoded.getJSONObject(0);
        assertFalse(item.has("id"));

        List<BackupManager.BookmarkBackup> decoded = BackupManager.decodeBookmarks(encoded);
        assertEquals(1, decoded.size());
        assertEquals(2, decoded.get(0).surah);
        assertEquals(255, decoded.get(0).ayah);
        assertEquals("مراجعة", decoded.get(0).label);
        assertEquals(1_765_000_000_000L, decoded.get(0).createdAt);
    }

    @Test
    public void versionOneBackupWithoutBookmarksRemainsSupported() throws Exception {
        JSONObject legacy = new JSONObject().put("app", "mushafi").put("version", 1);
        assertTrue(BackupManager.decodeBookmarkPayload(legacy, 1).isEmpty());
    }

    @Test
    public void versionTwoBackupMustContainBookmarkArray() throws Exception {
        JSONObject incomplete = new JSONObject().put("app", "mushafi").put("version", 2);
        try {
            BackupManager.decodeBookmarkPayload(incomplete, 2);
            fail("version 2 backup without bookmarks should be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected: reject malformed payload before restoring any preferences.
        }
    }

    @Test
    public void invalidBookmarkReferenceIsRejected() throws Exception {
        JSONArray invalid = new JSONArray().put(new JSONObject()
                .put("surah", 115).put("ayah", 1).put("label", ""));
        try {
            BackupManager.decodeBookmarks(invalid);
            fail("out-of-range reference should be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    @Test
    public void duplicateBookmarkReferenceIsRejected() throws Exception {
        JSONObject item = new JSONObject().put("surah", 2).put("ayah", 10).put("label", "");
        JSONArray invalid = new JSONArray().put(item).put(new JSONObject(item.toString()));
        try {
            BackupManager.decodeBookmarks(invalid);
            fail("duplicate references should be rejected before restore");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }
}
