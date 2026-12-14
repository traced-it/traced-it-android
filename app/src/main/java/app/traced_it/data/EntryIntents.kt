package app.traced_it.data

import android.content.Intent
import android.content.IntentFilter
import app.traced_it.BuildConfig
import app.traced_it.data.database.Entry
import app.traced_it.data.database.NoneUnit
import app.traced_it.data.database.units

object EntryIntents {
    /**
     * Standard action to insert a new entry.
     *
     * It is a copy of [Intent.ACTION_CREATE_NOTE], because that value is only available on API >= 34.
     */
    private const val ACTION_CREATE_NOTE = "android.intent.action.CREATE_NOTE"

    /**
     * Voice assistant action to insert a new entry.
     *
     * It is a copy of `com.google.android.gms.actions.NoteIntents.ACTION_CREATE_NOTE`, because that value is only
     * available in the `com.google.android.gms` library.
     */
    private const val GMS_ACTION_CREATE_NOTE = "com.google.android.gms.actions.CREATE_NOTE"

    private const val ACTION_SHORTCUT_PINNED = "app.traced_it.action.SHORTCUT_PINNED"

    private const val EXTRA_ENTRY_AMOUNT = "app.traced_it.extra.ENTRY_AMOUNT"
    private const val EXTRA_ENTRY_AMOUNT_UNIT = "app.traced_it.extra.ENTRY_AMOUNT_UNIT"
    private const val EXTRA_SHORTCUT_ID = "app.traced_it.extra.SHORTCUT_ID"

    fun createRepeatIntent(entry: Entry, shortcutId: String): Intent = with(entry) {
        Intent(ACTION_CREATE_NOTE).apply {
            putExtra(EXTRA_ENTRY_AMOUNT, amount)
            putExtra(EXTRA_ENTRY_AMOUNT_UNIT, amountUnit.id)
            putExtra(Intent.EXTRA_TEXT, content)
            putExtra(EXTRA_SHORTCUT_ID, shortcutId)
        }
    }

    fun createShortcutPinnedCallbackIntent(): Intent =
        Intent(ACTION_SHORTCUT_PINNED).setPackage(BuildConfig.APPLICATION_ID)

    fun createShortcutPinnedIntentFilter(): IntentFilter =
        IntentFilter(ACTION_SHORTCUT_PINNED)

    fun consumeIntent(intent: Intent): Entry? = with(intent) {
        when (action) {
            ACTION_CREATE_NOTE,
            GMS_ACTION_CREATE_NOTE,
                -> {
                action = null // Consume
                val amount = getDoubleExtra(EXTRA_ENTRY_AMOUNT, 0.0)
                val amountUnit = getStringExtra(EXTRA_ENTRY_AMOUNT_UNIT)?.let { unitId ->
                    units.firstOrNull { unit -> unit.id == unitId }
                }
                val content = listOf(
                    getStringExtra(Intent.EXTRA_SUBJECT),
                    getStringExtra(Intent.EXTRA_TEXT),
                ).filter { !it.isNullOrBlank() }.joinToString(", ")
                Entry(
                    amount = amount,
                    amountUnit = amountUnit ?: NoneUnit,
                    content = content,
                    createdAt = -1L,
                )
            }

            else -> null
        }
    }

    fun getShortcutId(intent: Intent): String? = intent.getStringExtra(EXTRA_SHORTCUT_ID)
}
