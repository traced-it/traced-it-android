package app.traced_it

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import app.traced_it.data.EntryShortcutManager
import app.traced_it.ui.MainNavigation
import app.traced_it.ui.MainViewModel
import app.traced_it.ui.components.LocalClock
import app.traced_it.ui.theme.AppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.time.Clock

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var clock: Clock

    @Inject
    lateinit var entryShortcutManager: EntryShortcutManager

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            Log.i(TAG, "Creating activity with intent ${intent.action}")
            viewModel.handleIntent(intent)
            entryShortcutManager.reportShortcutUsed(intent)
        }

        enableEdgeToEdge()

        setContent {
            AppTheme {
                CompositionLocalProvider(LocalClock provides clock) {
                    MainNavigation()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.i(TAG, "New intent ${intent.action}")
        viewModel.handleIntent(intent)
        entryShortcutManager.reportShortcutUsed(intent)
    }

    private companion object {
        const val TAG = "MainActivity"
    }
}
