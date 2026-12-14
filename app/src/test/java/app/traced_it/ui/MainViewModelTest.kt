package app.traced_it.ui

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import androidx.lifecycle.SavedStateHandle
import app.traced_it.BuildConfig
import app.traced_it.R
import app.traced_it.data.EntryCsvStore
import app.traced_it.data.FakeLog
import app.traced_it.data.database.ClothingSizeUnit
import app.traced_it.data.database.DoubleUnit
import app.traced_it.data.database.Entry
import app.traced_it.data.database.FractionUnit
import app.traced_it.data.database.NoneUnit
import app.traced_it.data.database.SmallNumbersChoiceUnit
import app.traced_it.data.di.FakeEntryRepository
import app.traced_it.data.di.FakeEntryShortcutManager
import app.traced_it.data.di.FakeUserPreferenceRepository
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.io.ByteArrayOutputStream
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.TimeZone
import java.util.UUID

class MainViewModelTest {
    private val log = FakeLog
    private val resources: Resources = mock {
        on { getString(R.string.app_name) } doReturn "traced it"
        on { getString(R.string.entry_unit_clothing_choice_l) } doReturn "L"
        on { getString(R.string.entry_unit_clothing_choice_m) } doReturn "M"
        on { getString(R.string.entry_unit_clothing_choice_s) } doReturn "S"
        on { getString(R.string.entry_unit_clothing_choice_xl) } doReturn "XL"
        on { getString(R.string.entry_unit_clothing_choice_xs) } doReturn "XS"
        on { getString(R.string.entry_unit_clothing_name) } doReturn "clothing"
        on { getString(R.string.entry_unit_color_blue) } doReturn "blue"
        on { getString(R.string.entry_unit_color_green) } doReturn "green"
        on { getString(R.string.entry_unit_color_name) } doReturn "color"
        on { getString(R.string.entry_unit_color_orange) } doReturn "orange"
        on { getString(R.string.entry_unit_color_red) } doReturn "red"
        on { getString(R.string.entry_unit_color_yellow) } doReturn "yellow"
        on { getString(R.string.entry_unit_emoticon_happy) } doReturn "\uD83D\uDE0A"
        on { getString(R.string.entry_unit_emoticon_name) } doReturn "emoticon"
        on { getString(R.string.entry_unit_emoticon_neutral) } doReturn "\uD83D\uDE10"
        on { getString(R.string.entry_unit_emoticon_sad) } doReturn "\uD83D\uDE41"
        on { getString(R.string.entry_unit_emoticon_very_happy) } doReturn "\uD83D\uDE01"
        on { getString(R.string.entry_unit_emoticon_very_sad) } doReturn "\uD83D\uDE1E"
        on { getString(R.string.entry_unit_fraction_name) } doReturn "fraction"
        on { getString(R.string.entry_unit_fraction_choice_one_quarter) } doReturn "1/4"
        on { getString(R.string.entry_unit_fraction_choice_one_third) } doReturn "1/3"
        on { getString(R.string.entry_unit_fraction_choice_one_half) } doReturn "1/2"
        on { getString(R.string.entry_unit_fraction_choice_three_quarters) } doReturn "3/4"
        on { getString(R.string.entry_unit_fraction_choice_whole) } doReturn "1"
        on { getString(R.string.entry_unit_portion_name) } doReturn "portion"
        on { getString(R.string.entry_unit_portion_choice_1) } doReturn "1x"
        on { getString(R.string.entry_unit_portion_choice_2) } doReturn "2x"
        on { getString(R.string.entry_unit_portion_choice_3) } doReturn "3x"
        on { getString(R.string.entry_unit_portion_choice_4) } doReturn "4x"
        on { getString(R.string.entry_unit_portion_choice_5) } doReturn "5x"
        on { getString(R.string.entry_unit_star_name) } doReturn "stars"
        on { getString(R.string.entry_unit_star_no) } doReturn "☆"
        on { getString(R.string.entry_unit_star_yes) } doReturn "★"
        on { getString(R.string.entry_unit_double_name) } doReturn "number"
        on { getString(R.string.entry_unit_none_name) } doReturn "no unit"
        on {
            getString(
                R.string.list_export_filtered_filename,
                "traced it",
                Build.MODEL,
                "Unicode 0___ emoji _ slash _ backslash _ dash - underscore _ dot _ colon _",
            )
        } doReturn "traced it notes ${Build.MODEL} filter Unicode 0___ emoji _ slash _ backslash _ dash - underscore _ dot _ colon _.csv"
        on {
            getQuantityString(R.plurals.list_export_finished, 5, 5)
        } doReturn "Exported 5 notes"
        on { getString(R.string.list_export_in_progress) } doReturn "Exporting notes…"
        on {
            getString(
                R.string.list_import_failed_column_parsing_error,
                "createdAt",
                "INVALID_DATE"
            )
        } doReturn "Failed to parse \"createdAt\" value \"INVALID_DATE\""
        on { getString(R.string.list_import_finished_delimiter) } doReturn " "
        on {
            getQuantityString(R.plurals.list_import_finished_imported, 1, 1)
        } doReturn "Imported 1 note."
        on {
            getQuantityString(R.plurals.list_import_finished_skipped, 1, 1)
        } doReturn "Skipped 1 note."
        for (i in 2..7) {
            on {
                getQuantityString(R.plurals.list_import_finished_imported, i, i)
            } doReturn "Imported $i notes."
            on {
                getQuantityString(R.plurals.list_import_finished_skipped, i, i)
            } doReturn "Skipped $i notes."
        }
        on { getString(R.string.list_import_finished_empty) } doReturn "Empty CSV file"
        on { getString(R.string.list_import_finished_delimiter) } doReturn " "
        on { getString(R.string.list_import_in_progress) } doReturn "Importing notes…"
    }
    private val applicationContext: Context = mock {
        on { packageName } doReturn BuildConfig.APPLICATION_ID
        on { checkPermission(any(), any(), any()) } doReturn PackageManager.PERMISSION_DENIED
    }
    private val context: Context = mock {
        on { resources } doReturn resources
        on { applicationContext } doReturn applicationContext
    }
    private val entryCsvStore = EntryCsvStore(context)
    private val userPreferenceRepository = FakeUserPreferenceRepository()

    @Before
    fun before() {
        // Set time zone, so that CSV export produces the same result when
        // tested and doesn't depend on the time zone of the machine that is
        // running the tests.
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
    }

    @Test
    fun `importEntriesCsv inserts valid entries, updates entries with the same uuid, and continues after an error`() =
        runTest {
            val entryRepository = FakeEntryRepository(emptyList())
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )

            @Suppress("GrazieInspectionRunner", "SpellCheckingInspection")
            // language=csv
            val csv = """
                createdAt,content,amountFormatted,amount,amountUnit,uuid
                2025-02-01T18:00:22.755+01:00,"Red apples",,0.0,NONE,8be47977-3577-4534-993c-c14f2fccc8ef
                2025-02-01T18:00:21.000+01:00,"Red apples duplicate",,0.0,NONE,8be47977-3577-4534-993c-c14f2fccc8ef
                2025-02-01T15:18:43.189+01:00,"Yellow bananas",2x,2.0,SMALL_NUMBERS_CHOICE,85f2ff1f-1424-40ac-b45e-e8381d84005b
                2025-02-01T15:16:56.985+01:00,"Green kiwis",L,3.0,CLOTHING_SIZE,98fb296e-29f3-4e6e-b7d2-646976cd2e0f
                2025-02-01T15:00:00.000+01:00,"Purple grapes",3.14,3.14,DOUBLE,eee93824-8533-455e-8622-0dc2a24ef584
                2025-02-01T07:00:00.000+01:00,"Pineapple",1/3,0.333,FRACTION,7fa18ae8-191d-46d1-bd86-748e9014ef33
                INVALID_DATE,"Green kiwis invalid",,0.0,NONE,d05d1809-8574-457f-a273-fd2509f1d034
                2025-02-01T01:59:38.771+01:00,"Green kiwis after failure",,0.0,NONE,5a38ff2d-39f5-43b6-a3e4-f84814693f35
            """.trimIndent().byteInputStream()
            entryViewModel.importEntriesCsv(csv, log = log).join()

            val expectedEntries = listOf(
                Entry(
                    amount = 0.0,
                    amountUnit = NoneUnit,
                    content = "Red apples duplicate",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        18,
                        0,
                        21,
                        0,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 2,
                    uuid = UUID.fromString("8be47977-3577-4534-993c-c14f2fccc8ef"),
                ),
                Entry(
                    amount = 2.0,
                    amountUnit = SmallNumbersChoiceUnit,
                    content = "Yellow bananas",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        18,
                        43,
                        189_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 3,
                    uuid = UUID.fromString("85f2ff1f-1424-40ac-b45e-e8381d84005b"),
                ),
                Entry(
                    amount = 3.0,
                    amountUnit = ClothingSizeUnit,
                    content = "Green kiwis",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        16,
                        56,
                        985_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 4,
                    uuid = UUID.fromString("98fb296e-29f3-4e6e-b7d2-646976cd2e0f"),
                ),
                Entry(
                    amount = 3.14,
                    amountUnit = DoubleUnit,
                    content = "Purple grapes",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        0,
                        0,
                        0,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 5,
                    uuid = UUID.fromString("eee93824-8533-455e-8622-0dc2a24ef584"),
                ),
                Entry(
                    amount = 0.333,
                    amountUnit = FractionUnit,
                    content = "Pineapple",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        7,
                        0,
                        0,
                        0,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 6,
                    uuid = UUID.fromString("7fa18ae8-191d-46d1-bd86-748e9014ef33"),
                ),
                Entry(
                    amount = 0.0,
                    amountUnit = NoneUnit,
                    content = "Green kiwis after failure",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        1,
                        59,
                        38,
                        771_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 7,
                    uuid = UUID.fromString("5a38ff2d-39f5-43b6-a3e4-f84814693f35"),
                ),
            )
            val resultEntries = entryRepository.entries.first()
            assertEquals(expectedEntries.size, resultEntries.size)
            for ((expectedEntry, fakeEntry) in expectedEntries zip resultEntries) {
                assertEquals(expectedEntry, fakeEntry)
            }
            assertEquals(
                Message(
                    "Imported 7 notes. Skipped 1 note. Failed to parse \"createdAt\" value \"INVALID_DATE\"",
                    type = Message.Type.ERROR,
                    duration = Message.Duration.LONG,
                ),
                entryViewModel.message.first(),
            )
        }

    @Test
    fun `importEntriesCsv updates and undeletes existing entries`() =
        runTest {
            val entryRepository = FakeEntryRepository(
                listOf(
                    Entry(
                        amount = 0.0,
                        amountUnit = NoneUnit,
                        content = "Red apples undelete",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            18,
                            0,
                            22,
                            755_000_000,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 1,
                        uuid = UUID.fromString("8be47977-3577-4534-993c-c14f2fccc8ef"),
                        deleted = false,
                    ),
                    Entry(
                        amount = 3.0,
                        amountUnit = ClothingSizeUnit,
                        content = "Green kiwis undelete",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            15,
                            16,
                            56,
                            985_000_000,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 2,
                        uuid = UUID.fromString("98fb296e-29f3-4e6e-b7d2-646976cd2e0f"),
                        deleted = true,
                    ),
                )
            )
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )

            @Suppress("GrazieInspectionRunner", "SpellCheckingInspection")
            // language=csv
            val csv = """
                createdAt,content,amountFormatted,amount,amountUnit,uuid
                2025-02-01T18:00:55.755+01:00,"Red apples undelete",,5.9,DOUBLE,8be47977-3577-4534-993c-c14f2fccc8ef
                2025-02-01T15:16:33.985+01:00,"Green kiwis undelete",XL,4.0,CLOTHING_SIZE,98fb296e-29f3-4e6e-b7d2-646976cd2e0f
            """.trimIndent().byteInputStream()
            entryViewModel.importEntriesCsv(csv, log = log).join()

            val expectedEntries = listOf(
                Entry(
                    amount = 5.9,
                    amountUnit = DoubleUnit,
                    content = "Red apples undelete",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        18,
                        0,
                        55,
                        755_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 3,
                    uuid = UUID.fromString("8be47977-3577-4534-993c-c14f2fccc8ef"),
                    deleted = false,
                ),
                Entry(
                    amount = 4.0,
                    amountUnit = ClothingSizeUnit,
                    content = "Green kiwis undelete",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        16,
                        33,
                        985_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 4,
                    uuid = UUID.fromString("98fb296e-29f3-4e6e-b7d2-646976cd2e0f"),
                    deleted = false,
                ),
            )
            val resultEntries = entryRepository.entries.first()
            assertEquals(expectedEntries.size, resultEntries.size)
            for ((expectedEntry, fakeEntry) in expectedEntries zip resultEntries) {
                assertEquals(expectedEntry, fakeEntry)
            }
            assertEquals(
                Message(
                    "Imported 2 notes.",
                    type = Message.Type.SUCCESS,
                    duration = Message.Duration.LONG,
                ),
                entryViewModel.message.first(),
            )
        }

    @Test
    fun `importEntriesCsv skips entries with the same createdAt, undeletes existing entries, and continues after an error, when there is no uuid column`() =
        runTest {
            val entryRepository = FakeEntryRepository(
                listOf(
                    Entry(
                        amount = 0.0,
                        amountUnit = NoneUnit,
                        content = "Red apples",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            18,
                            0,
                            22,
                            755_000_000,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 1,
                        uuid = UUID.fromString("8be47977-3577-4534-993c-c14f2fccc8ef"),
                        deleted = false,
                    ),
                    Entry(
                        amount = 3.0,
                        amountUnit = ClothingSizeUnit,
                        content = "Green kiwis undelete",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            15,
                            16,
                            56,
                            985_000_000,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 2,
                        uuid = UUID.fromString("98fb296e-29f3-4e6e-b7d2-646976cd2e0f"),
                        deleted = true,
                    ),
                )
            )
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )

            // language=csv
            val csv = """
                createdAt,content,amountFormatted,amount,amountUnit
                2025-02-01T18:00:22.755+01:00,"Red apples duplicate",,0.0,NONE
                2025-02-01T15:18:43.189+01:00,"Yellow bananas",2x,2.0,SMALL_NUMBERS_CHOICE
                INVALID_DATE,"Green kiwis invalid",,0.0,NONE
                2025-02-01T15:16:56.985+01:00,"Green kiwis undelete",L,3.0,CLOTHING_SIZE
            """.trimIndent().byteInputStream()
            entryViewModel.importEntriesCsv(csv, log = log).join()

            val expectedEntries = listOf(
                Entry(
                    amount = 0.0,
                    amountUnit = NoneUnit,
                    content = "Red apples",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        18,
                        0,
                        22,
                        755_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    deleted = false,
                    uid = 1,
                ),
                Entry(
                    amount = 2.0,
                    amountUnit = SmallNumbersChoiceUnit,
                    content = "Yellow bananas",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        18,
                        43,
                        189_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    deleted = false,
                    uid = 3,
                ),
                Entry(
                    amount = 3.0,
                    amountUnit = ClothingSizeUnit,
                    content = "Green kiwis undelete",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        16,
                        56,
                        985_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    deleted = false,
                    uid = 2,
                ),
            )
            val resultEntries = entryRepository.entries.first()
            assertEquals(expectedEntries.size, resultEntries.size)
            val testUuid = UUID.randomUUID()
            for ((expectedEntry, fakeEntry) in expectedEntries zip resultEntries) {
                assertEquals(expectedEntry.copy(uuid = testUuid), fakeEntry.copy(uuid = testUuid))
            }
            assertEquals(
                Message(
                    "Imported 1 note. Skipped 3 notes. Failed to parse \"createdAt\" value \"INVALID_DATE\"",
                    type = Message.Type.ERROR,
                    duration = Message.Duration.LONG,
                ),
                entryViewModel.message.first(),
            )
        }

    @Test
    fun `importEntriesCsv inserts entries from a CSV that has human-readable data in the amount and amountUnit columns`() =
        runTest {
            val entryRepository = FakeEntryRepository(emptyList())
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )

            // language=csv
            val csv = """
                createdAt,content,amount,amountUnit
                2025-02-01T18:00:22.755+01:00,"Red apples",0.0,no unit
                2025-02-01T15:18:43.189+01:00,"Yellow bananas",2.0,portion
                2025-02-01T15:16:56.985+01:00,"Green kiwis",3.0,clothing
                2025-02-01T15:00:00.000+01:00,"Purple grapes",3.14,number
                2025-02-01T07:00:00.000+01:00,"Pineapple",0.333,fraction
            """.trimIndent().byteInputStream()
            entryViewModel.importEntriesCsv(csv, log = log).join()

            val expectedEntries = listOf(
                Entry(
                    amount = 0.0,
                    amountUnit = NoneUnit,
                    content = "Red apples",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        18,
                        0,
                        22,
                        755_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 1,
                ),
                Entry(
                    amount = 2.0,
                    amountUnit = SmallNumbersChoiceUnit,
                    content = "Yellow bananas",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        18,
                        43,
                        189_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 2,
                ),
                Entry(
                    amount = 3.0,
                    amountUnit = ClothingSizeUnit,
                    content = "Green kiwis",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        16,
                        56,
                        985_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 3,
                ),
                Entry(
                    amount = 3.14,
                    amountUnit = DoubleUnit,
                    content = "Purple grapes",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        0,
                        0,
                        0,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 4,
                ),
                Entry(
                    amount = 0.333,
                    amountUnit = FractionUnit,
                    content = "Pineapple",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        7,
                        0,
                        0,
                        0,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uid = 5,
                ),
            )
            val resultEntries = entryRepository.entries.first()
            assertEquals(expectedEntries.size, resultEntries.size)
            val testUuid = UUID.randomUUID()
            for ((expectedEntry, fakeEntry) in expectedEntries zip resultEntries) {
                assertEquals(expectedEntry.copy(uuid = testUuid), fakeEntry.copy(uuid = testUuid))
            }
            assertEquals(
                Message(
                    "Imported ${expectedEntries.size} notes.",
                    type = Message.Type.SUCCESS,
                    duration = Message.Duration.LONG,
                ),
                entryViewModel.message.first(),
            )
        }

    @Test
    fun `importEntriesCsv inserts entries from a CSV that has time zone string without the colon sign`() =
        runTest {
            val entryRepository = FakeEntryRepository(emptyList())
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )

            @Suppress("GrazieInspectionRunner", "SpellCheckingInspection")
            // language=csv
            val csv = """
                createdAt,content,amountFormatted,amount,amountUnit,uuid
                2025-02-01T18:00:22.755+0100,"Red apples",,0.0,NONE,8be47977-3577-4534-993c-c14f2fccc8ef
                2025-02-01T15:16:56.985-0300,"Green kiwis",L,3.0,CLOTHING_SIZE,98fb296e-29f3-4e6e-b7d2-646976cd2e0f
            """.trimIndent().byteInputStream()
            entryViewModel.importEntriesCsv(csv, log = log).join()

            val expectedEntries = listOf(
                Entry(
                    amount = 3.0,
                    amountUnit = ClothingSizeUnit,
                    content = "Green kiwis",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        15,
                        16,
                        56,
                        985_000_000,
                        ZoneOffset.of("-03:00")
                    ).toInstant().toEpochMilli(),
                    uuid = UUID.fromString("98fb296e-29f3-4e6e-b7d2-646976cd2e0f"),
                    uid = 2,
                ),
                Entry(
                    amount = 0.0,
                    amountUnit = NoneUnit,
                    content = "Red apples",
                    createdAt = OffsetDateTime.of(
                        2025,
                        2,
                        1,
                        18,
                        0,
                        22,
                        755_000_000,
                        ZoneOffset.of("+01:00")
                    ).toInstant().toEpochMilli(),
                    uuid = UUID.fromString("8be47977-3577-4534-993c-c14f2fccc8ef"),
                    uid = 1,
                ),
            )
            val resultEntries = entryRepository.entries.first()
            assertEquals(expectedEntries.size, resultEntries.size)
            val testUuid = UUID.randomUUID()
            for ((expectedEntry, fakeEntry) in expectedEntries zip resultEntries) {
                assertEquals(expectedEntry.copy(uuid = testUuid), fakeEntry.copy(uuid = testUuid))
            }
            assertEquals(
                Message(
                    "Imported ${expectedEntries.size} notes.",
                    type = Message.Type.SUCCESS,
                    duration = Message.Duration.LONG,
                ),
                entryViewModel.message.first(),
            )
        }

    @Test
    fun `importEntriesCsv does not import any entries and returns an error message when the CSV file is empty`() =
        runTest {
            val entryRepository = FakeEntryRepository(emptyList())
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )

            // language=csv
            val csv = "".byteInputStream()
            entryViewModel.importEntriesCsv(csv, log = log).join()

            val resultEntries = entryRepository.entries.first()
            assertEquals(0, resultEntries.size)
            assertEquals(
                Message(
                    "Empty CSV file",
                    type = Message.Type.ERROR,
                    duration = Message.Duration.LONG,
                ),
                entryViewModel.message.first(),
            )
        }

    @Test
    fun `exportEntriesCsv writes all entries`() =
        runTest {
            val entryRepository = FakeEntryRepository(
                listOf(
                    Entry(
                        amount = 0.0,
                        amountUnit = NoneUnit,
                        content = "Red apples",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            18,
                            0,
                            22,
                            755_000_000,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 1,
                        uuid = UUID.fromString("8be47977-3577-4534-993c-c14f2fccc8ef"),
                    ),
                    Entry(
                        amount = 2.0,
                        amountUnit = SmallNumbersChoiceUnit,
                        content = "Yellow bananas",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            15,
                            18,
                            43,
                            189_000_000,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 2,
                        uuid = UUID.fromString("85f2ff1f-1424-40ac-b45e-e8381d84005b"),
                    ),
                    Entry(
                        amount = 3.0,
                        amountUnit = ClothingSizeUnit,
                        content = "Green kiwis",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            15,
                            16,
                            56,
                            985_000_000,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 3,
                        uuid = UUID.fromString("98fb296e-29f3-4e6e-b7d2-646976cd2e0f"),
                    ),
                    Entry(
                        amount = 3.14,
                        amountUnit = DoubleUnit,
                        content = "Purple grapes",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            15,
                            0,
                            0,
                            0,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 4,
                        uuid = UUID.fromString("eee93824-8533-455e-8622-0dc2a24ef584"),
                    ),
                    Entry(
                        amount = 0.333,
                        amountUnit = FractionUnit,
                        content = "Pineapple",
                        createdAt = OffsetDateTime.of(
                            2025,
                            2,
                            1,
                            7,
                            0,
                            0,
                            0,
                            ZoneOffset.of("+01:00")
                        ).toInstant().toEpochMilli(),
                        uid = 5,
                        uuid = UUID.fromString("7fa18ae8-191d-46d1-bd86-748e9014ef33"),
                    ),
                )
            )
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )

            val csv = ByteArrayOutputStream().apply {
                entryViewModel.exportEntriesCsv(this, entryRepository.filterAsSequence(null), log = log).join()
            }.toString()

            assertEquals(
                @Suppress("GrazieInspectionRunner", "SpellCheckingInspection")
                // language=csv
                """
                    createdAt,content,amountFormatted,amount,amountUnit,uuid
                    2025-02-01T14:00:22.755-03:00,Red apples,,0.0,NONE,8be47977-3577-4534-993c-c14f2fccc8ef
                    2025-02-01T11:18:43.189-03:00,Yellow bananas,2x,2.0,SMALL_NUMBERS_CHOICE,85f2ff1f-1424-40ac-b45e-e8381d84005b
                    2025-02-01T11:16:56.985-03:00,Green kiwis,L,3.0,CLOTHING_SIZE,98fb296e-29f3-4e6e-b7d2-646976cd2e0f
                    2025-02-01T11:00:00.000-03:00,Purple grapes,3.14,3.14,DOUBLE,eee93824-8533-455e-8622-0dc2a24ef584
                    2025-02-01T03:00:00.000-03:00,Pineapple,1/3,0.333,FRACTION,7fa18ae8-191d-46d1-bd86-748e9014ef33
                """.trimIndent().replace("\n", "\r\n") + "\r\n",
                csv,
            )
            assertEquals(
                Message(
                    "Exported 5 notes",
                    type = Message.Type.SUCCESS,
                    duration = Message.Duration.LONG,
                ),
                entryViewModel.message.first(),
            )
        }

    @Test
    fun `requestExportFiltered sets import export state with sanitized query in filename`() =
        runTest {
            val entryRepository = FakeEntryRepository(emptyList())
            val entryViewModel = MainViewModel(
                context = context,
                entryCsvStore = entryCsvStore,
                entryRepository = entryRepository,
                entryShortcutManager = FakeEntryShortcutManager(),
                userPreferenceRepository = userPreferenceRepository,
                savedStateHandle = SavedStateHandle(),
            )
            entryViewModel.filter("Unicode 0žš中 emoji \uD83D\uDE42 slash / backslash \\ dash - underscore _ dot . colon :")
            entryViewModel.requestExportFiltered()
            assertEquals(
                ImportExportState.ExportFilteredRequested(
                    filename = "traced it notes null filter Unicode 0___ emoji _ slash _ backslash _ dash - underscore _ dot _ colon _.csv"
                ),
                entryViewModel.importExportState.first(),
            )
        }
}
