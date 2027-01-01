package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.ui.components.TachiCategorySheet
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryPick

/** The categories of the works of [pick]; [onPick] gets the state of every row by name. */
@Composable
internal fun SourceCategorySheet(
    pick: SourceCategoryPick,
    onPick: (Map<String, ToggleableState>) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiCategorySheet(
        picks = pick.picks,
        onConfirm = onPick,
        onDismiss = onDismiss,
    )
}
