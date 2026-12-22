package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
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
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.isEpubExportable
import eu.kanade.tachiyomi.feature.manga.state.readAsTarget

@Suppress("LongParameterList") // The bar callbacks are separate inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryTopBar(
    state: EntryUiState,
    isTitleShown: Boolean,
    actions: EntryActions,
    onFilter: () -> Unit,
    onScanlators: () -> Unit,
    onSearch: () -> Unit = {},
) {
    val isLoaded = !state.isLoading && !state.isMissing
    val choices = state.massChoices
    var pending by remember { mutableStateOf<EntryMassAction?>(null) }
    // J2K asks before removing downloads or marking every chapter; downloads start at once.
    val request = { action: EntryMassAction ->
        if (action.isConfirmed) pending = action else actions.onMassAction(action)
    }

    pending?.let { action ->
        EntryMassConfirmDialog(
            action = action,
            onConfirm = {
                pending = null
                actions.onMassAction(action)
            },
            onDismiss = { pending = null },
        )
    }

    TopAppBar(
        title = {
            AnimatedVisibility(visible = isTitleShown, enter = fadeIn(), exit = fadeOut()) {
                Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.entry_back),
                onClick = actions.onBack,
            )
        },
        actions = {
            if (isLoaded && state.chapters.size > 1) {
                TachiIconButton(
                    icon = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.entry_search_chapters),
                    onClick = onSearch,
                )
            }

            if (isLoaded && choices.isDownloadable) {
                EntryDownloadMenuButton(onAction = request, onSelectionEvent = actions.onSelectionEvent)
            }

            if (isLoaded) {
                FilterButton(isActive = state.listSettings.shown.hasFilter, onClick = onFilter)
                TachiIconButton(
                    icon = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.entry_edit),
                    onClick = { actions.onEditEvent(EntryEditEvent.Opened) },
                )
            }

            OverflowMenu(
                state = state.takeIf { isLoaded },
                actions = actions,
                onScanlators = onScanlators,
                onMassAction = request,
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

// [state] is null until the work loads; only migrate and merge show then.
@Composable
private fun OverflowMenu(
    state: EntryUiState?,
    actions: EntryActions,
    onScanlators: () -> Unit,
    onMassAction: (EntryMassAction) -> Unit,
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
            state?.let { loaded ->
                WorkEntries(state = loaded, onEvent = { event -> pick { actions.onWorkEvent(event) } }) {
                    pick(onScanlators)
                }

                EntryMassOverflowEntries(
                    choices = loaded.massChoices,
                    onPick = pick,
                    onAction = onMassAction,
                    onSelectionEvent = actions.onSelectionEvent,
                )
            }

            actions.merge?.let { merge ->
                MenuEntry(if (merge.isMerged) R.string.entry_merged_sources else R.string.entry_merge_with) {
                    pick(merge.onClick)
                }
            }

            // J2K's canMigrate: a library work from an online source that is not merged.
            val isMigratable =
                state != null && state.isFavorite && !state.header.isLocal && actions.merge?.isMerged != true

            if (isMigratable) MenuEntry(R.string.entry_migrate) { pick(actions.onMigrate) }
        }
    }
}

@Composable
private fun WorkEntries(
    state: EntryUiState,
    onEvent: (EntryWorkEvent) -> Unit,
    onScanlators: () -> Unit,
) {
    MenuEntry(R.string.entry_refresh) { onEvent(EntryWorkEvent.Refreshed) }

    if (state.scanlators.order.size > 1) {
        MenuEntry(R.string.entry_scanlators, onScanlators)
    }

    state.readAsTarget?.let { kind ->
        ReadAsEntry(kind) { onEvent(EntryWorkEvent.ReadAs(kind)) }
    }

    if (state.isEpubExportable) {
        MenuEntry(R.string.entry_export_epub) { onEvent(EntryEpubEvent.Opened) }
    }
}

@Composable
private fun ReadAsEntry(
    kind: MediaKind,
    onClick: () -> Unit,
) {
    MenuEntry(if (kind == MediaKind.NOVEL) R.string.entry_read_as_book else R.string.entry_read_as_comic, onClick)
}

@Composable
private fun MenuEntry(
    label: Int,
    onClick: () -> Unit,
) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}
