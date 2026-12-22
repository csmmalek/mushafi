package com.csm.mushafi.data;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * الإصدار 2 أضاف فهرس البحث والعلامات المرجعية، والإصدار 3 أضاف التنزيلات.
 * تُرحّل الإصدارات السابقة صراحةً حتى لا تُحذف العلامات أو بيانات القرآن عند التحديث.
 */
@Database(
        entities = {SurahEntity.class, AyahEntity.class, SearchEntity.class, BookmarkEntity.class, DownloadEntity.class},
        version = 3,
        exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    /** v1 contained only Quran surah/ayah tables; add the derived search index and empty bookmarks. */
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `search_ayahs` ("
                    + "`surah` INTEGER NOT NULL, `ayah` INTEGER NOT NULL, `normalized` TEXT NOT NULL, "
                    + "PRIMARY KEY(`surah`, `ayah`))");
            db.execSQL("CREATE TABLE IF NOT EXISTS `bookmarks` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `surah` INTEGER NOT NULL, "
                    + "`ayah` INTEGER NOT NULL, `label` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bookmarks_surah_ayah` "
                    + "ON `bookmarks` (`surah`, `ayah`)");
        }
    };

    /** v2 added only the downloads table; bookmarks and Quran records remain untouched. */
    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `downloads` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `server` TEXT NOT NULL, "
                    + "`surah` INTEGER NOT NULL, `reciterName` TEXT NOT NULL, `moshafName` TEXT NOT NULL, "
                    + "`url` TEXT NOT NULL, `path` TEXT NOT NULL, `state` TEXT NOT NULL, "
                    + "`bytesDone` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL, `attempts` INTEGER NOT NULL, "
                    + "`lastError` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_downloads_server_surah` "
                    + "ON `downloads` (`server`, `surah`)");
        }
    };

    private static volatile AppDatabase instance;

    public abstract QuranDao quranDao();

    public abstract DownloadDao downloadDao();

    public static AppDatabase get(android.content.Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(), AppDatabase.class, "mushafi.db")
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                            .build();
                }
            }
        }
        return instance;
    }
}
