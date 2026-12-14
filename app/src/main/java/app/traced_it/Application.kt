package app.traced_it

import android.util.Log
import app.traced_it.data.EntryShortcutManager
import app.traced_it.data.di.ApplicationScope
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import android.app.Application as AppApplication

@HiltAndroidApp
class Application : AppApplication() {
    @Inject
    @ApplicationScope
    lateinit var coroutineScope: CoroutineScope

    @Inject
    lateinit var entryShortcutManager: EntryShortcutManager

    override fun onCreate() {
        super.onCreate()

        coroutineScope.launch {
            try {
                entryShortcutManager.setDynamicShortcuts()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unknown error when setting dynamic shortcuts", e)
            }
        }
    }

    private companion object {
        const val TAG = "Application"
    }
}
