package eu.kanade.tachiyomi.widget.preference

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.preference.Preference
import com.google.android.material.bottomsheet.BottomSheetBehavior
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.OrderedSelection
import eu.kanade.tachiyomi.widget.ComposeBottomSheetDialog
import eu.kanade.tachiyomi.widget.ReorderableToggleList
import eu.kanade.tachiyomi.data.preference.Preference as StoredPreference

// 8SIX -->

/**
 * A setting that is an ordered list with fallbacks ([OrderedSelection]): its summary lists what is on, in order, and
 * tapping it opens a sheet to drag the entries into order and turn them on or off.
 */
class OrderedSelectionPreference(
    private val activity: Activity?,
    context: Context,
) : Preference(context) {
    /** Where the order is saved. */
    lateinit var store: StoredPreference<String>

    /** The entries as they are now, saved or from the defaults. */
    var items: () -> List<OrderedSelection.Item> = { emptyList() }

    /** The entries as they are before the user changes anything, for the Reset button. */
    var defaultItems: () -> List<OrderedSelection.Item> = { emptyList() }

    var label: (String) -> String = { it }

    /** How many entries must stay on. 0 lets every entry be turned off, then [noneSummary] is shown. */
    var minEnabled = 1

    var noneSummary: String? = null

    /** Explains the list at the top of the sheet. */
    var info: String? = null

    override fun onAttached() {
        super.onAttached()
        updateSummary()
    }

    private fun updateSummary() {
        val on = items().filter { it.enabled }
        summary =
            if (on.isEmpty()) {
                noneSummary
            } else {
                on.joinToString(" › ") { label(it.key) }
            }
    }

    override fun onClick() {
        val activity = activity as? ComponentActivity ?: return
        val dialog = ComposeBottomSheetDialog(activity)
        dialog.setContent {
            Content(
                initial = items(),
                onReset = defaultItems,
                onSave = { saved ->
                    store.set(OrderedSelection.encode(saved))
                    updateSummary()
                    dialog.dismiss()
                },
                onCancel = { dialog.dismiss() },
            )
        }
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
        dialog.show()
    }

    @Composable
    private fun Content(
        initial: List<OrderedSelection.Item>,
        onReset: () -> List<OrderedSelection.Item>,
        onSave: (List<OrderedSelection.Item>) -> Unit,
        onCancel: () -> Unit,
    ) {
        val keys = remember { mutableStateListOf(*initial.map { it.key }.toTypedArray()) }
        val off = remember { mutableStateListOf(*initial.filter { !it.enabled }.map { it.key }.toTypedArray()) }
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
        ) {
            Text(
                title?.toString().orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Text(
                listOfNotNull(info, stringResource(R.string.ordered_selection_info)).joinToString("\n\n"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            ReorderableToggleList(
                keys = keys,
                off = off,
                label = label,
                minEnabled = minEnabled,
                switches = true,
            )
            Row(
                horizontalArrangement = Arrangement.End,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                TextButton(onClick = {
                    val defaults = onReset()
                    keys.clear()
                    keys.addAll(defaults.map { it.key })
                    off.clear()
                    off.addAll(defaults.filter { !it.enabled }.map { it.key })
                }) { Text(stringResource(R.string.reset)) }
                TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
                TextButton(onClick = {
                    onSave(keys.map { OrderedSelection.Item(it, it !in off) })
                }) { Text(stringResource(R.string.save)) }
            }
        }
    }
}
// 8SIX <--
