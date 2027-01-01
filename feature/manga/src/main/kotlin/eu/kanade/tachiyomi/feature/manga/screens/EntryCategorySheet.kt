package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.core.ui.components.TachiCategorySheet
import eu.kanade.tachiyomi.core.ui.components.checkedNames
import eu.kanade.tachiyomi.feature.manga.state.EntryCategoryPick

/** J2K's category sheet, when adding the work asks where it goes or the user edits its categories. */
@Composable
internal fun EntryCategorySheet(
    pick: EntryCategoryPick,
    onPick: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit = {},
) {
    val picks =
        remember(pick) {
            pick.names.map { name ->
                CategoryPick(
                    name = name,
                    state = ToggleableState(name in pick.selected),
                    depth = pick.depths[name] ?: 0,
                )
            }
        }

    TachiCategorySheet(
        picks = picks,
        onConfirm = { states -> onPick(states.checkedNames()) },
        onDismiss = onDismiss,
        onCreate = onCreate,
    )
}
