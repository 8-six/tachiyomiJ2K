package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val RECENTS_MORE_TAG = "recents_more_action"

/** The ⋮ of the Recents tab: its own entries, then the [overflowItems] of the app, which every tab has. */
@Composable
internal fun RecentsOverflowMenu(
    onHistoryClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onLibraryUpdate: () -> Unit,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)?,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    // The menu closes before the entry acts, so a page it opens does not come back to an open menu.
    val pick = { action: () -> Unit ->
        isExpanded = false
        action()
    }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(RECENTS_MORE_TAG),
        )
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            TachiMenuAction(
                label = stringResource(R.string.recents_update_library),
                icon = rememberVectorPainter(Icons.Default.Refresh),
                onClick = { pick(onLibraryUpdate) },
            )
            TachiMenuDivider()
            TachiMenuAction(
                label = stringResource(R.string.recents_history),
                icon = painterResource(R.drawable.ic_history_24dp),
                onClick = { pick(onHistoryClick) },
            )
            TachiMenuAction(
                label = stringResource(R.string.recents_download_queue),
                icon = painterResource(R.drawable.ic_file_download_24dp),
                onClick = { pick(onDownloadsClick) },
            )

            if (overflowItems != null) {
                TachiMenuDivider()
                overflowItems { isExpanded = false }
            }
        }
    }
}
