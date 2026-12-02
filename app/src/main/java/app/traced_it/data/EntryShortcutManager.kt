package app.traced_it.data

import android.content.Context
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import app.traced_it.R
import app.traced_it.data.database.Entry
import app.traced_it.data.database.EntryDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import java.util.Locale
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
        entryDao.getLatest(limit)
            .catch { Log.e(TAG, "Observing recent entries failed, shortcuts will stop syncing", it) }
            .map { entries -> entries.map { it.toRepeatShortcut(context) } }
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

    private fun Entry.toRepeatShortcut(context: Context): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, "repeat_entry_$uid")
            .setShortLabel(content.take(10))
            .setLongLabel(
                formatContentWithAmountAndCreatedAt(
                    context.resources,
                    Locale.getDefault(),
                    TimeZone.currentSystemDefault(),
                ).take(25)
            )
            .setIcon(IconCompat.createWithResource(context, R.drawable.add_24px))
            .setIntent(EntryIntents.createRepeatIntent(this))
            .build()

    private companion object {
        const val TAG = "EntryShortcutManager"
    }
}
