package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.core.ui.components.TachiCategorySheet
import eu.kanade.tachiyomi.core.ui.components.checkedNames
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.categoryChange

/**
 * The categories of [keys], or of the picked works when it is null. [picks] is read once, so the ticks do not move
 * under the finger.
 */
@Suppress("UnstableCollections") // The works do not change while the sheet is open.
@Composable
internal fun LibraryCategorySheet(
    picks: () -> List<CategoryPick>,
    onEvent: (LibraryEvent) -> Unit,
    onDismiss: () -> Unit,
    keys: Set<WorkKey>? = null,
) {
    val defaultName = stringResource(R.string.library_category_default)
    val opening = remember { picks() }

    TachiCategorySheet(
        picks = opening,
        onConfirm = { states ->
            onEvent(
                LibraryEvent.SelectionCategoriesSet(
                    change = categoryChange(initial = opening, states = states),
                    movedTo = movedTo(states = states, defaultName = defaultName),
                    keys = keys,
                ),
            )
            onDismiss()
        },
        onDismiss = onDismiss,
        onCreate = { name -> onEvent(LibraryEvent.CategoryCreated(name)) },
    )
}

// J2K names the category in the snackbar when the works end in exactly one, or in none.
private fun movedTo(
    states: Map<String, ToggleableState>,
    defaultName: String,
): String? {
    val checked = states.checkedNames()
    val isPartial = states.containsValue(ToggleableState.Indeterminate)

    return when {
        isPartial -> null
        checked.isEmpty() -> defaultName
        else -> checked.singleOrNull()
    }
}
