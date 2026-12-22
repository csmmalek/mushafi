package com.csm.mushafi.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class AppDatabaseMigrationTest {

    @Test
    public void v1ToV3KeepsQuranRowsAndAddsNewTables() {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "migration-v1-test.db";
        context.deleteDatabase(name);
        LegacyV1Database old = Room.databaseBuilder(context, LegacyV1Database.class, name)
                .allowMainThreadQueries().build();
        AppDatabase migrated = null;
        try {
            SupportSQLiteDatabase raw = old.getOpenHelper().getWritableDatabase();
            raw.execSQL("INSERT INTO `surahs` (`number`, `ayahCount`) VALUES (1, 7)");
            raw.execSQL("INSERT INTO `ayahs` (`id`, `surah`, `ayah`, `text`) VALUES (1, 1, 1, 'kept')");
            old.close();

            migrated = openCurrent(context, name);
            assertEquals(7, migrated.quranDao().allSurahs().get(0).ayahCount);
            assertEquals("kept", migrated.quranDao().ayahsOfSurah(1).get(0).text);
            assertTrue(migrated.quranDao().allBookmarks().isEmpty());
            assertTrue(migrated.downloadDao().all().isEmpty());
        } finally {
            old.close();
            if (migrated != null) {
                migrated.close();
            }
            context.deleteDatabase(name);
        }
    }

    @Test
    public void v2ToV3PreservesBookmarks() {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "migration-v2-test.db";
        context.deleteDatabase(name);
        LegacyV2Database old = Room.databaseBuilder(context, LegacyV2Database.class, name)
                .allowMainThreadQueries().build();
        AppDatabase migrated = null;
        try {
            SupportSQLiteDatabase raw = old.getOpenHelper().getWritableDatabase();
            raw.execSQL("INSERT INTO `surahs` (`number`, `ayahCount`) VALUES (2, 286)");
            raw.execSQL("INSERT INTO `bookmarks` (`id`, `surah`, `ayah`, `label`, `createdAt`) "
                    + "VALUES (1, 2, 255, 'keep this bookmark', 12345)");
            old.close();

            migrated = openCurrent(context, name);
            assertEquals(1, migrated.quranDao().allBookmarks().size());
            BookmarkEntity bookmark = migrated.quranDao().allBookmarks().get(0);
            assertEquals(2, bookmark.surah);
            assertEquals(255, bookmark.ayah);
            assertEquals("keep this bookmark", bookmark.label);
            assertEquals(12345L, bookmark.createdAt);
            assertTrue(migrated.downloadDao().all().isEmpty());
        } finally {
            old.close();
            if (migrated != null) {
                migrated.close();
            }
            context.deleteDatabase(name);
        }
    }

    private static AppDatabase openCurrent(Context context, String name) {
        return Room.databaseBuilder(context, AppDatabase.class, name)
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
                .allowMainThreadQueries()
                .build();
    }
}
