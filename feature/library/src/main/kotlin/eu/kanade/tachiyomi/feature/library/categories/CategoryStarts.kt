package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsGroup
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsItem
import eu.kanade.tachiyomi.feature.library.R

/** The category the library opens on and the one that new works go to. */
@Composable
internal fun CategoryStarts(
    state: CategoriesUiState,
    onEvent: (CategoriesEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = state.categories.items
    val offered = rows.filterNot { row -> row.id in state.hiddenIds }
    val newWorksIds = listOf(NEW_WORKS_ASK, 0) + rows.map { row -> row.id.toInt() }

    TachiSettingsGroup(
        items =
            listOf(
                TachiSettingsItem.Menu(
                    label = stringResource(R.string.library_open_on),
                    options = listOf(stringResource(R.string.library_last_viewed)) + offered.map { row -> row.name },
                    selected = offered.indexOfFirst { row -> row.id == state.openingId.toLong() } + 1,
                    onSelect = { index ->
                        val id = if (index == 0) 0 else offered[index - 1].id.toInt()

                        onEvent(CategoriesEvent.OpeningPicked(id))
                    },
                ),
                TachiSettingsItem.Menu(
                    label = stringResource(R.string.library_new_works_in),
                    options =
                        listOf(
                            stringResource(R.string.library_ask),
                            stringResource(R.string.library_category_default),
                        ) + rows.map { row -> row.name },
                    // Every value that names no category asks, as a deleted category's does.
                    selected = newWorksIds.indexOf(state.newWorksId).coerceAtLeast(0),
                    onSelect = { index -> onEvent(CategoriesEvent.NewWorksPicked(newWorksIds[index])) },
                ),
            ),
        modifier = modifier,
    )
}
