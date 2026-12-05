package app.traced_it.data

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import app.traced_it.R
import app.traced_it.data.database.Entry
import app.traced_it.data.database.EntryDao
import app.traced_it.data.extensions.canonicalString
import app.traced_it.data.extensions.md5Hex
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EntryShortcutManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val entryDao: EntryDao,
) {
    suspend fun setDynamicShortcuts(dispatcher: CoroutineDispatcher = Dispatchers.Default) = withContext(dispatcher) {
        val max = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
        val staticCount = ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_MANIFEST).size
        val limit = (max - staticCount).coerceAtLeast(0)
        entryDao.getLatest(20)
            .catch { Log.e(TAG, "Observing recent entries failed, shortcuts will stop syncing", it) }
            .map { entries -> entries.toRepeatShortcuts(limit) }
            .distinctUntilChanged()
            .collect { shortcutInfoList ->
                try {
                    val success = ShortcutManagerCompat.setDynamicShortcuts(context, shortcutInfoList)
                    if (!success) {
                        Log.w(TAG, "Failed to set dynamic shortcuts, maybe the app is in the background")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Unknown error when setting dynamic shortcuts", e)
                }
            }
    }

    fun reportShortcutUsed(intent: Intent) {
        val shortcutId = EntryIntents.getShortcutId(intent)
        if (shortcutId != null) {
            ShortcutManagerCompat.reportShortcutUsed(context, shortcutId)
        }
    }

    private fun List<Entry>.toRepeatShortcuts(limit: Int): List<ShortcutInfoCompat> =
        buildMap<String, ShortcutInfoCompat> {
            for (entry in this@toRepeatShortcuts) {
                if (size >= limit) {
                    break
                }
                with(entry) {
                    // Use a hash of content, amount and unit instead of the entry uid as the shortcut id, so that when
                    // the shortcut is pinned and updated in the database, then the pinned content, amount and unit are
                    // never mutated
                    val hash = listOf(content, amount.canonicalString(), amountUnit.id)
                        .joinToString { "${it.length}:$it" }
                        .md5Hex()
                    val shortcutId = "repeat_entry_$hash"
                    // Add a new shortcut unless there is a shortcut with the same id already, so that when there are
                    // several entries with the same content, amount and unit in the database, then there are no
                    // duplicate shortcuts
                    putIfAbsent(shortcutId, entry.toRepeatShortcut(shortcutId))
                }
            }
        }.values.toList()

    private fun Entry.toRepeatShortcut(shortcutId: String): ShortcutInfoCompat {
        return ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(formatContentWithAmount(context.resources).take(25))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_shortcut_repeat))
            .setIntent(EntryIntents.createRepeatIntent(this, shortcutId))
            .build()
    }

    private companion object {
        const val TAG = "EntryShortcutManager"
    }
}
