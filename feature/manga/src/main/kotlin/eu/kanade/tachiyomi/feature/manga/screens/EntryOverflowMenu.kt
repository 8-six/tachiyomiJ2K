package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryTrackingEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.isEpubExportable
import eu.kanade.tachiyomi.feature.manga.state.readAsTarget
import eu.kanade.tachiyomi.core.ui.R as UiR

private enum class MenuPage(
    val title: Int,
) {
    ROOT(UiR.string.ui_more_options),
    TRACKING(R.string.entry_tracking),
    REMOVE_DOWNLOADS(R.string.entry_remove_downloads),
}

/**
 * J2K's overflow menu, with its icons. Tracking and remove downloads open their entries in place, under their title,
 * as J2K's submenus do. [state] is null until the work loads; only migrate and merge show then.
 */
@Composable
internal fun EntryOverflowMenu(
    state: EntryUiState?,
    actions: EntryActions,
    onScanlators: () -> Unit,
    onMassAction: (EntryMassAction) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(MenuPage.ROOT) }
    val pick = { action: () -> Unit ->
        isOpen = false
        action()
    }

    Box {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = {
                page = MenuPage.ROOT
                isOpen = true
            },
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            TachiMenuPages(page = page) { shownPage ->
                if (shownPage !=
                    MenuPage.ROOT
                ) {
                    TachiMenuTitle(title = stringResource(shownPage.title), onBack = { page = MenuPage.ROOT })
                }

                when (shownPage) {
                    MenuPage.ROOT -> {
                        RootEntries(
                            state = state,
                            actions = actions,
                            onPick = pick,
                            onPage = { page = it },
                            onScanlators = onScanlators,
                            onMassAction = onMassAction,
                        )
                    }

                    MenuPage.TRACKING -> {
                        TrackingEntries(actions = actions, onPick = pick)
                    }

                    MenuPage.REMOVE_DOWNLOADS -> {
                        RemoveEntries(
                            hasBookmarks = state?.run { massChoices.hasBookmarks } == true,
                            onPick = pick,
                            onMassAction = onMassAction,
                            onSelectionEvent = actions.onSelectionEvent,
                        )
                    }
                }
            }
        }
    }
}

@Suppress("LongParameterList", "CyclomaticComplexMethod", "CognitiveComplexMethod") // One flat list of entries.
@Composable
private fun ColumnScope.RootEntries(
    state: EntryUiState?,
    actions: EntryActions,
    onPick: (() -> Unit) -> Unit,
    onPage: (MenuPage) -> Unit,
    onScanlators: () -> Unit,
    onMassAction: (EntryMassAction) -> Unit,
) {
    val loaded = state

    if (loaded != null) {
        MarkEntries(state = loaded, onPick = onPick, onMassAction = onMassAction)

        if (actions.tracking != null) {
            Entry(R.string.entry_tracking, painterResource(R.drawable.ic_sync_24dp), hasMore = true) {
                onPage(MenuPage.TRACKING)
            }
        }

        // Without a linked tracker there is nothing to refresh.
        if (actions.tracking != null && actions.tracking.linkedCount > 0) {
            Entry(R.string.entry_tracking_refresh, painterResource(R.drawable.ic_history_24dp)) {
                onPick { actions.onWorkEvent(EntryTrackingEvent.Refreshed) }
            }
        }

        if (loaded.massChoices.hasDownloads) {
            Entry(R.string.entry_remove_downloads, painterResource(R.drawable.ic_download_off_24dp), hasMore = true) {
                onPage(MenuPage.REMOVE_DOWNLOADS)
            }
        }

        Entry(UiR.string.ui_edit, rememberVectorPainter(Icons.Filled.Edit)) {
            onPick { actions.onEditEvent(EntryEditEvent.Opened) }
        }

        TachiDivider()
        Entry(UiR.string.ui_refresh, rememberVectorPainter(Icons.Filled.Refresh)) {
            onPick { actions.onWorkEvent(EntryWorkEvent.Refreshed) }
        }

        if (loaded.scanlators.order.size > 1) {
            Entry(R.string.entry_scanlators, painterResource(R.drawable.ic_person_outline_24dp)) {
                onPick(onScanlators)
            }
        }

        loaded.readAsTarget?.let { kind ->
            val label = if (kind == MediaKind.NOVEL) R.string.entry_read_as_book else R.string.entry_read_as_comic

            Entry(label, painterResource(UiR.drawable.ic_book_24dp)) {
                onPick { actions.onWorkEvent(EntryWorkEvent.ReadAs(kind)) }
            }
        }

        if (loaded.isEpubExportable) {
            Entry(R.string.entry_export_epub, painterResource(R.drawable.ic_file_download_24dp)) {
                onPick { actions.onWorkEvent(EntryEpubEvent.Opened) }
            }
        }
    }

    actions.merge?.let { merge ->
        Entry(
            label = if (merge.isMerged) R.string.entry_merged_sources else R.string.entry_merge_with,
            icon = painterResource(R.drawable.ic_call_merge_24dp),
        ) {
            onPick(merge.onClick)
        }
    }

    // J2K's canMigrate: a library work from an online source that is not merged.
    val isMigratable = state != null && state.isFavorite && !state.header.isLocal && actions.merge?.isMerged != true

    if (isMigratable) {
        Entry(R.string.entry_migrate, painterResource(R.drawable.ic_swap_horiz_24dp)) { onPick(actions.onMigrate) }
    }
}

@Composable
private fun ColumnScope.MarkEntries(
    state: EntryUiState,
    onPick: (() -> Unit) -> Unit,
    onMassAction: (EntryMassAction) -> Unit,
) {
    if (state.massChoices.hasUnread) {
        Entry(R.string.entry_mark_all_read, painterResource(R.drawable.ic_done_all_24dp)) {
            onPick { onMassAction(EntryMassAction.MARK_ALL_READ) }
        }
    }

    if (state.massChoices.hasRead) {
        Entry(R.string.entry_mark_all_unread, painterResource(R.drawable.ic_eye_off_24dp)) {
            onPick { onMassAction(EntryMassAction.MARK_ALL_UNREAD) }
        }
    }
}

@Composable
private fun ColumnScope.TrackingEntries(
    actions: EntryActions,
    onPick: (() -> Unit) -> Unit,
) {
    Entry(R.string.entry_tracking_edit_all, rememberVectorPainter(Icons.Filled.Edit)) {
        onPick { actions.tracking?.run { onClick() } }
    }

    Entry(R.string.entry_tracking_preferred, rememberVectorPainter(Icons.Filled.Star)) {
        onPick { actions.onWorkEvent(EntryTrackingEvent.PreferredServiceRequested) }
    }

    Entry(R.string.entry_tracking_sync, painterResource(R.drawable.ic_auto_fix_24dp)) {
        onPick { actions.onWorkEvent(EntryTrackingEvent.DetailsSyncRequested) }
    }
}

@Composable
private fun ColumnScope.RemoveEntries(
    hasBookmarks: Boolean,
    onPick: (() -> Unit) -> Unit,
    onMassAction: (EntryMassAction) -> Unit,
    onSelectionEvent: (EntrySelectionEvent) -> Unit,
) {
    Entry(R.string.entry_remove_all, painterResource(R.drawable.ic_delete_24dp)) {
        onPick { onMassAction(EntryMassAction.REMOVE_ALL) }
    }

    if (hasBookmarks) {
        Entry(R.string.entry_remove_non_bookmarked, painterResource(R.drawable.ic_bookmark_outline_24dp)) {
            onPick { onMassAction(EntryMassAction.REMOVE_NON_BOOKMARKED) }
        }
    }

    Entry(R.string.entry_remove_read, painterResource(R.drawable.ic_done_all_24dp)) {
        onPick { onMassAction(EntryMassAction.REMOVE_READ) }
    }

    Entry(R.string.entry_download_custom_range, painterResource(UiR.drawable.ic_select_all_24dp)) {
        onPick { onSelectionEvent(EntrySelectionEvent.RangeStarted(EntryBulkAction.DELETE_DOWNLOAD)) }
    }
}

@Composable
private fun Entry(
    label: Int,
    icon: Painter,
    hasMore: Boolean = false,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon =
            if (hasMore) {
                { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            } else {
                null
            },
        onClick = onClick,
    )
}
