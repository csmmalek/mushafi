package com.csm.mushafi.data;

import androidx.room.Database;
import androidx.room.RoomDatabase;

/** Test fixture matching the installed v2 schema, which already contains user bookmarks. */
@Database(entities = {SurahEntity.class, AyahEntity.class, SearchEntity.class, BookmarkEntity.class},
        version = 2, exportSchema = false)
abstract class LegacyV2Database extends RoomDatabase {
}
