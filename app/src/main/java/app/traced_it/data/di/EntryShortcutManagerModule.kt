package app.traced_it.data.di

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.traced_it.data.DefaultEntryShortcutManager
import app.traced_it.data.EntryRepository
import app.traced_it.data.EntryShortcutManager
import app.traced_it.data.database.Entry
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object EntryShortcutManagerModule {
    @Provides
    @Singleton
    fun provideEntryShortcutManager(
        @ApplicationContext context: Context,
        entryRepository: EntryRepository,
    ): EntryShortcutManager = DefaultEntryShortcutManager(context, entryRepository)
}

class FakeEntryShortcutManager : EntryShortcutManager {
    override fun createPinnedShortcut(entry: Entry) {}

    override val pinnedShortcutSupported = true

    override fun registerShortcutPinnedReceiver(receiver: BroadcastReceiver) {}

    override suspend fun setDynamicShortcuts(dispatcher: CoroutineDispatcher) {}

    override fun reportShortcutUsed(intent: Intent) {}
}
