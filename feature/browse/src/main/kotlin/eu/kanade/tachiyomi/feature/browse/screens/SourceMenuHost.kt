package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.components.SourceRowMenu
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent

/** A source's [content] with the menu that its long press opens. */
@Composable
internal fun SourceMenuHost(
    row: BrowseSourceRow,
    actions: BrowseListActions,
    content: @Composable (onLongClick: () -> Unit) -> Unit,
) {
    var isMenuOpen by rememberSaveable { mutableStateOf(false) }
    val source = row.source
    val openLatest: (() -> Unit)? =
        if (source.isLatestSupported) {
            { actions.onOpen(source, true) }
        } else {
            null
        }

    val openSettings = actions.onSettings?.takeIf { source.isConfigurable }

    Box {
        content { isMenuOpen = true }
        SourceRowMenu(
            isExpanded = isMenuOpen,
            isPinned = row.isPinned,
            onDismiss = { isMenuOpen = false },
            onLatestClick = openLatest,
            onPinClick = { actions.onEvent(BrowseEvent.PinToggled(source.id)) },
            onHideClick = { actions.onHide(source) },
            onSettingsClick = openSettings?.let { open -> { open(source) } },
        )
    }
}
