package app.traced_it.data

import androidx.paging.PagingSource
import app.traced_it.data.database.Entry
import app.traced_it.data.database.EntryDao
import app.traced_it.data.database.EntryDraft
import app.traced_it.data.database.NoneUnit
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Clock

interface EntryRepository {
    val clock: Clock

    fun count(): Flow<Int>

    suspend fun getByUid(uid: Int): Entry?

    suspend fun getByUuid(uuid: UUID): Entry?

    suspend fun getByCreatedAt(createdAt: Long): Entry?

    suspend fun getIndexOf(uid: Int, unsafeQuery: String?): Int

    fun getLatest(limit: Int): Flow<List<Entry>>

    fun filter(unsafeQuery: String?): PagingSource<Int, Entry>

    fun filterAsSequence(unsafeQuery: String?): Sequence<Entry>

    suspend fun insert(entry: Entry): Long

    suspend fun insertOrReplaceAll(entries: List<Entry>)

    suspend fun update(vararg entries: Entry): Int

    suspend fun delete(uid: Int)

    suspend fun restore(uid: Int)

    suspend fun deleteAll()

    suspend fun restoreAll()

    suspend fun cleanupDeleted()

    suspend fun getFirstDraft(): EntryDraft?

    suspend fun upsertEntryFromDraft(draft: EntryDraft): Int?

    suspend fun insertDraft(draft: EntryDraft): Long

    suspend fun upsertDraft(draft: EntryDraft)

    suspend fun deleteDraft(draft: EntryDraft)

    fun createDraftToInsert(): EntryDraft =
        EntryDraft(
            amount = 0.0,
            amountUnit = NoneUnit,
            content = "",
            createdAt = clock.now().toEpochMilliseconds(),
            entryUid = -1,
            uid = 0,
        )

    fun createDraftToRepeat(entry: Entry): EntryDraft =
        with(entry) {
            EntryDraft(
                amount = amount,
                amountUnit = amountUnit,
                content = content,
                createdAt = clock.now().toEpochMilliseconds(),
                entryUid = -1,
                uid = 0,
            )
        }

    fun createDraftToUpdate(entry: Entry): EntryDraft =
        with(entry) {
            EntryDraft(
                amount = amount,
                amountUnit = amountUnit,
                content = content,
                createdAt = createdAt,
                entryUid = uid,
                uid = 0,
            )
        }
}

class DefaultEntryRepository @Inject constructor(
    override val clock: Clock,
    private val entryDao: EntryDao,
) : EntryRepository {
    override fun count(): Flow<Int> = entryDao.count()

    override fun filter(unsafeQuery: String?) = entryDao.filter(unsafeQuery)

    override fun filterAsSequence(unsafeQuery: String?) = entryDao.filterAsSequence(unsafeQuery)

    override suspend fun getByUid(uid: Int) = entryDao.getByUid(uid)

    override suspend fun getByUuid(uuid: UUID) = entryDao.getByUuid(uuid)

    override suspend fun getByCreatedAt(createdAt: Long) = entryDao.getByCreatedAt(createdAt)

    override suspend fun getIndexOf(uid: Int, unsafeQuery: String?) = entryDao.getIndexOf(uid, unsafeQuery)

    override fun getLatest(limit: Int) = entryDao.getLatest(limit)

    override suspend fun insert(entry: Entry) = entryDao.insert(entry)

    override suspend fun insertOrReplaceAll(entries: List<Entry>) = entryDao.insertOrReplaceAll(entries)

    override suspend fun update(vararg entries: Entry) = entryDao.update(*entries)

    override suspend fun delete(uid: Int) = entryDao.delete(uid)

    override suspend fun restore(uid: Int) = entryDao.restore(uid)

    override suspend fun deleteAll() = entryDao.deleteAll()

    override suspend fun restoreAll() = entryDao.restoreAll()

    override suspend fun cleanupDeleted() = entryDao.cleanupDeleted()

    override suspend fun getFirstDraft() = entryDao.getFirstDraft()

    override suspend fun upsertEntryFromDraft(draft: EntryDraft) = entryDao.upsertEntryFromDraft(draft)

    override suspend fun insertDraft(draft: EntryDraft) = entryDao.insertDraft(draft)

    override suspend fun upsertDraft(draft: EntryDraft) = entryDao.upsertDraft(draft)

    override suspend fun deleteDraft(draft: EntryDraft) = entryDao.deleteDraft(draft)
}
