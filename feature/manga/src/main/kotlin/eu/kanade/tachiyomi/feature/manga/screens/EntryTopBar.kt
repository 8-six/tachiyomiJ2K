package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryTopBar(
    state: EntryUiState,
    actions: EntryActions,
    onFilter: () -> Unit,
    onScanlators: () -> Unit,
) {
    val isLoaded = !state.isLoading && !state.isMissing

    TopAppBar(
        title = { Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        actions = {
            if (isLoaded) {
                TachiIconButton(
                    icon = if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription =
                        stringResource(
                            if (state.isFavorite) R.string.entry_remove_from_library else R.string.entry_add_to_library,
                        ),
                    onClick = { actions.onWorkEvent(EntryWorkEvent.FavoriteToggled) },
                )
                FilterButton(isActive = state.listSettings.shown.hasFilter, onClick = onFilter)
                TachiIconButton(
                    icon = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.entry_edit),
                    onClick = { actions.onEditEvent(EntryEditEvent.Opened) },
                )
            }

            OverflowMenu(
                isLoaded = isLoaded,
                hasScanlators = state.scanlators.order.size > 1,
                actions = actions,
                onScanlators = onScanlators,
            )
        },
    )
}

// The filter button takes the primary color while a filter is on, as J2K's does.
@Composable
private fun FilterButton(
    isActive: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_filter_list_24dp),
            contentDescription = stringResource(R.string.entry_filter_and_sort),
            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OverflowMenu(
    isLoaded: Boolean,
    hasScanlators: Boolean,
    actions: EntryActions,
    onScanlators: () -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val pick = { action: () -> Unit ->
        isOpen = false
        action()
    }

    Box {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.entry_more),
            onClick = { isOpen = true },
        )

        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (isLoaded) {
                MenuEntry(R.string.entry_refresh) { pick { actions.onWorkEvent(EntryWorkEvent.Refreshed) } }
                MenuEntry(R.string.entry_share) { pick { actions.onWorkEvent(EntryWorkEvent.Shared) } }
                MenuEntry(R.string.entry_open_in_browser) {
                    pick { actions.onWorkEvent(EntryWorkEvent.OpenedInBrowser) }
                }

                if (hasScanlators) {
                    MenuEntry(R.string.entry_scanlators) { pick(onScanlators) }
                }
            }

            MenuEntry(R.string.entry_migrate) { pick(actions.onMigrate) }
        }
    }
}

@Composable
private fun MenuEntry(
    label: Int,
    onClick: () -> Unit,
) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}
