package app.traced_it.data.di

import androidx.paging.PagingSource
import androidx.paging.PagingState
import app.traced_it.data.EntryRepository
import app.traced_it.data.database.ClothingSizeUnit
import app.traced_it.data.database.DoubleUnit
import app.traced_it.data.database.Entry
import app.traced_it.data.database.EntryDraft
import app.traced_it.data.database.FractionUnit
import app.traced_it.data.database.NoneUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ListFlowPagingSource<T : Any>(
    private val listFlow: Flow<List<T>>,
) : PagingSource<Int, T>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        try {
            val pageKey = params.key ?: 0
            val pageSize = params.loadSize

            val items = listFlow.first()

            val startIndex = pageKey * pageSize
            val endIndex = minOf(startIndex + pageSize, items.size)

            val nextKey = if (endIndex < items.size) pageKey + 1 else null
            val prevKey = if (pageKey > 0) pageKey - 1 else null

            val pageItems = if (startIndex < items.size) {
                items.subList(startIndex, endIndex)
            } else {
                emptyList()
            }

            return LoadResult.Page(
                data = pageItems,
                prevKey = prevKey,
                nextKey = nextKey,
            )
        } catch (e: Exception) {
            return LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, T>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchorPosition)?.nextKey?.minus(1)
        }
    }
}

class FakeEntryRepository @Inject constructor(
    initialEntries: List<Entry> = defaultFakeEntries,
    initialEntryDrafts: List<EntryDraft> = emptyList(),
) : EntryRepository {
    override val clock: Clock = Clock.System

    private val _entries: MutableStateFlow<List<Entry>> = MutableStateFlow(initialEntries)
    val entries: Flow<List<Entry>> =
        _entries.map {
            it
                .filter { entry -> !entry.deleted }
                .sortedBy { entry -> entry.createdAt }
                .reversed()
        }

    private var lastPagingSource: PagingSource<Int, Entry>? = null

    private fun updateEntries(entries: List<Entry>) {
        _entries.value = entries
        lastPagingSource?.invalidate()
    }

    override fun count() = _entries.map { it.size }

    override fun filter(unsafeQuery: String?) =
        ListFlowPagingSource(
            if (unsafeQuery.isNullOrEmpty()) {
                entries
            } else {
                entries.map {
                    it.filter { entry -> unsafeQuery in entry.content }
                }
            }
        ).also {
            lastPagingSource = it
        }

    override fun filterAsSequence(unsafeQuery: String?) =
        _entries.value
            .filter { entry -> !entry.deleted && (unsafeQuery.isNullOrEmpty() || unsafeQuery in entry.content) }
            .sortedBy { entry -> entry.createdAt }
            .reversed()
            .asSequence()

    override suspend fun getByUid(uid: Int) =
        _entries.value.firstOrNull { it.uid == uid }

    override suspend fun getByUuid(uuid: UUID) =
        _entries.value.firstOrNull { it.uuid == uuid }

    override suspend fun getByCreatedAt(createdAt: Long) =
        _entries.value.firstOrNull { it.createdAt == createdAt }

    override fun getLatest(limit: Int): Flow<List<Entry>> =
        entries.map { it.take(limit) }

    override suspend fun getIndexOf(uid: Int, unsafeQuery: String?): Int {
        val entry = getByUid(uid) ?: return 0
        return _entries.value
            .filter { !it.deleted && it.createdAt > entry.createdAt }
            .size
    }

    override suspend fun insert(entry: Entry): Long {
        _entries.update { it + listOf(entry.autoGenerateUid(it)) }
        return _entries.value.size.toLong()
    }

    override suspend fun insertOrReplaceAll(entries: List<Entry>) {
        for (entry in entries) {
            var updated = false
            updateEntries(
                _entries.value.map {
                    if (it.uid == entry.uid || it.uuid == entry.uuid) {
                        updated = true
                        entry.autoGenerateUid(_entries.value)
                    } else {
                        it
                    }
                }
            )
            if (!updated) {
                insert(entry.autoGenerateUid(_entries.value))
            }
        }
    }

    private fun Entry.autoGenerateUid(entries: List<Entry>): Entry =
        if (uid > 0) {
            this
        } else {
            copy(uid = (entries.maxOfOrNull { it.uid } ?: 0) + 1)
        }

    override suspend fun update(vararg entries: Entry): Int {
        var updatedCount = 0
        for (entry in entries) {
            updateEntries(
                _entries.value.map {
                    if (it.uid == entry.uid) {
                        updatedCount++
                        entry
                    } else {
                        it
                    }
                }
            )
        }
        return updatedCount
    }

    override suspend fun delete(uid: Int) {
        updateEntries(
            _entries.value.map {
                if (it.uid == uid) {
                    it.copy(deleted = true)
                } else {
                    it
                }
            }
        )
    }

    override suspend fun restore(uid: Int) {
        updateEntries(
            _entries.value.map {
                if (it.uid == uid) {
                    it.copy(deleted = false)
                } else {
                    it
                }
            }
        )
    }

    override suspend fun deleteAll() {
        updateEntries(_entries.value.map { it.copy(deleted = true) })
    }

    override suspend fun restoreAll() {
        updateEntries(_entries.value.map { it.copy(deleted = false) })
    }

    override suspend fun cleanupDeleted() {
        updateEntries(_entries.value.filterNot { it.deleted })
    }

    private val _drafts: MutableStateFlow<List<EntryDraft>> = MutableStateFlow(initialEntryDrafts)

    override suspend fun getFirstDraft() =
        _drafts.value.firstOrNull()

    override suspend fun upsertEntryFromDraft(draft: EntryDraft): Int {
        val newEntryUid = if (draft.entryUid == -1) {
            val rowId = insert(
                with(draft) {
                    Entry(
                        amount = amount,
                        amountUnit = amountUnit,
                        content = content,
                        createdAt = createdAt,
                    )
                }
            )
            rowId.toInt()
        } else {
            updateEntries(
                _entries.value.map {
                    if (it.uid == draft.entryUid) {
                        with(draft) {
                            it.copy(
                                amount = amount,
                                amountUnit = amountUnit,
                                content = content,
                                createdAt = createdAt,
                            )
                        }
                    } else {
                        it
                    }
                }
            )
            draft.entryUid
        }
        deleteDraft(draft)
        return newEntryUid
    }

    override suspend fun insertDraft(draft: EntryDraft): Long {
        _drafts.value += draft
        return _drafts.value.size.toLong()
    }

    override suspend fun upsertDraft(draft: EntryDraft) {
        _drafts.value = if (draft.uid == 0) {
            _drafts.value + draft
        } else {
            _drafts.value.map {
                if (it.uid == draft.uid) {
                    draft
                } else {
                    it
                }
            }
        }
    }

    override suspend fun deleteDraft(draft: EntryDraft) {
        _drafts.value = _drafts.value.filterNot { it == draft }
    }
}

val demoEntries = listOf(
    Entry(
        amount = 4.0,
        amountUnit = ClothingSizeUnit,
        content = "Dewberry",
        createdAt = Clock.System.now().minus(30.seconds).toEpochMilliseconds(),
        uid = 1,
    ),
    Entry(
        amount = 0.0,
        amountUnit = NoneUnit,
        content = "Watered plants",
        createdAt = Clock.System.now().minus(9.minutes).toEpochMilliseconds(),
        uid = 2,
    ),
    Entry(
        amount = 25.0,
        amountUnit = NoneUnit,
        content = "Woke up",
        createdAt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            .atTime(7, 30)
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds(),
        uid = 3,
    ),
    Entry(
        amount = 0.5,
        amountUnit = FractionUnit,
        content = "Sleeping pill",
        createdAt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            .minus(DatePeriod(days = 1))
            .atTime(23, 10)
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds(),
        uid = 4,
    ),
    Entry(
        amount = 35.0,
        amountUnit = DoubleUnit,
        content = "Pull-ups",
        createdAt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            .minus(DatePeriod(days = 1))
            .atTime(9, 59)
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds(),
        uid = 5,
    ),
    Entry(
        amount = 50.0,
        amountUnit = DoubleUnit,
        content = "Squats",
        createdAt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            .minus(DatePeriod(days = 1))
            .atTime(9, 27)
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds(),
        uid = 6,
    ),
    Entry(
        amount = 0.0,
        amountUnit = NoneUnit,
        content = "Started using traced it",
        createdAt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            .minus(DatePeriod(days = 1))
            .atTime(9, 0)
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds(),
        uid = 7,
    ),
)

val defaultFakeEntries = listOf(
    *demoEntries.toTypedArray(),
    Entry(
        amount = 0.0,
        amountUnit = ClothingSizeUnit,
        content = """
            Jetpack Compose is Android’s recommended modern toolkit for building native UI. It simplifies and
            accelerates UI development on Android. Quickly bring your app to life with less code, powerful tools, and
            intuitive Kotlin APIs.
        """.trimIndent(),
        createdAt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            .minus(DatePeriod(days = 50))
            .atTime(16, 3)
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds(),
        uid = 8,
    ),
    Entry(
        amount = 0.0,
        amountUnit = NoneUnit,
        content = "Future",
        createdAt = Clock.System.now().plus(24.hours).toEpochMilliseconds(),
        uid = 9,
    ),
)
