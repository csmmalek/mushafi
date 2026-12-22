package com.csm.mushafi.data;

import androidx.room.Database;
import androidx.room.RoomDatabase;

/** Test fixture matching the installed v1 database schema. */
@Database(entities = {SurahEntity.class, AyahEntity.class}, version = 1, exportSchema = false)
abstract class LegacyV1Database extends RoomDatabase {
}
