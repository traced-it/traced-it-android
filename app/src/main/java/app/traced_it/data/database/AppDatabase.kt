package app.traced_it.data.database

import androidx.room.*
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Entry::class, EntryDraft::class, EntryFTS::class],
    version = 6,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = AppDatabase.AutoMigration2To3::class),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
@TypeConverters(EntryTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun getEntryDao(): EntryDao

    class AutoMigration2To3 : AutoMigrationSpec {
        override fun onPostMigrate(db: SupportSQLiteDatabase) {
            super.onPostMigrate(db)
            db.execSQL("INSERT INTO entry_fts(entry_fts) VALUES ('rebuild')")
        }
    }

    companion object {
        val migrations = arrayOf(
            object : Migration(5, 6) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    // Add unique index on 'uuid' and set fresh random 'uuid' on rows that have duplicate 'uuid'
                    db.execSQL(
                        @Suppress("GrazieInspectionRunner", "SpellCheckingInspection")
                        // language=roomsql
                        """
                        UPDATE Entry
                        SET uuid = RANDOMBLOB(16)
                        WHERE uid NOT IN (SELECT MIN(uid) FROM entry GROUP BY uuid)
                        """.trimIndent()
                    )
                    db.execSQL("DROP INDEX index_Entry_uuid")
                    db.execSQL("CREATE UNIQUE INDEX index_Entry_uuid ON Entry(uuid)")
                }
            }
        )
    }
}
