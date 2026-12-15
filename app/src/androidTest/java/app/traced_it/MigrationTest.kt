package app.traced_it

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.traced_it.data.database.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.util.UUID
import kotlin.uuid.Uuid

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val testDb = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    @Throws(IOException::class)
    fun migrateAll() {
        // Create the earliest version of the database.
        val db = helper.createDatabase(testDb, 1)
        db.use { db ->
            db.execSQL(
                "INSERT INTO Entry (amount, amountUnit, content, createdAt, uid) VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any>(
                    3.14,
                    "SMALL_NUMBERS_CHOICE",
                    "Yellow bananas",
                    System.currentTimeMillis(),
                    1,
                )
            )
        }

        // Open latest version of the database. Room validates the schema once all migrations execute.
        val migratedDb = Room
            .databaseBuilder(
                InstrumentationRegistry.getInstrumentation().targetContext,
                AppDatabase::class.java,
                testDb
            )
            .addMigrations(*AppDatabase.migrations)
            .build()
        migratedDb.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrateDuplicateUuid() = runBlocking {
        val createdAt = System.currentTimeMillis()
        val uuid = "7a9e46d2-025d-4b20-9296-7292d4aa21f6"

        // Create a version of the database that allowed duplicate UUIDs.
        val db = helper.createDatabase(testDb, 5)
        db.use { db ->
            db.execSQL(
                "INSERT INTO Entry (amount, amountUnit, content, createdAt, uid, uuid) VALUES (?, ?, ?, ?, ?, ?)",
                arrayOf<Any>(
                    3.14,
                    "DOUBLE",
                    "Dewberry",
                    createdAt,
                    1,
                    Uuid.parse(uuid).toByteArray(),
                )
            )
            db.execSQL(
                "INSERT INTO Entry (amount, amountUnit, content, createdAt, uid, uuid) VALUES (?, ?, ?, ?, ?, ?)",
                arrayOf<Any>(
                    0.5,
                    "FRACTION",
                    "Fig",
                    createdAt,
                    2,
                    Uuid.parse(uuid).toByteArray(),
                )
            )
        }

        // Open latest version of the database. Room validates the schema once all migrations execute.
        val migratedDb = Room
            .databaseBuilder(
                InstrumentationRegistry.getInstrumentation().targetContext,
                AppDatabase::class.java,
                testDb
            )
            .addMigrations(*AppDatabase.migrations)
            .build()
        try {
            val dao = migratedDb.getEntryDao()
            // The older entry that had duplicate 'uuid' is unchanged
            assertEquals(UUID.fromString(uuid), dao.getByUid(1)?.uuid)
            // The newer entry that had duplicate 'uuid' has a fresh random 'uuid'
            assertNotEquals(UUID.fromString(uuid), dao.getByUid(2)?.uuid)
        } finally {
            migratedDb.close()
        }
    }
}
