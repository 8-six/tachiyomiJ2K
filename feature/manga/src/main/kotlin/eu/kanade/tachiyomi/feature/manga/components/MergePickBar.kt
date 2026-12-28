package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionBar
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergePickUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val MERGE_PICK_BAR_TAG = "merge_pick_bar"

private val BarMargin = 8.dp
private val MergingSize = 32.dp

/**
 * Under the merge search: says to tap the works, then how many are picked, and merges them all at once. Closing it
 * drops the picks, or leaves the search when there are none.
 */
@Composable
fun MergePickBar(
    state: MergePickUiState,
    onMerge: () -> Unit,
    onClear: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasPicks = state.picked.isNotEmpty()
    val running = stringResource(R.string.entry_merge_running)

    TachiSelectionBar(
        count = state.picked.size,
        label = { picked ->
            if (picked == 0) {
                stringResource(R.string.entry_merge_pick_hint)
            } else {
                pluralStringResource(id = R.plurals.entry_selected_count, count = picked, picked)
            }
        },
        closeDescription = stringResource(if (hasPicks) R.string.entry_selection_close else UiR.string.ui_cancel),
        onClose = if (hasPicks) onClear else onLeave,
        modifier =
            modifier
                .navigationBarsPadding()
                .padding(scaled(BarMargin))
                .fillMaxWidth()
                .testTag(MERGE_PICK_BAR_TAG),
    ) {
        if (state.isMerging) {
            TachiLoadingIndicator(
                modifier =
                    Modifier
                        .padding(end = scaled(BarMargin))
                        .size(MergingSize)
                        .semantics { contentDescription = running },
            )
        } else if (hasPicks) {
            TachiFilledButton(onClick = onMerge, modifier = Modifier.padding(end = scaled(BarMargin))) {
                Text(stringResource(R.string.entry_merge_confirm))
            }
        }
    }
}
