package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val RECENTS_MORE_TAG = "recents_more_action"

/** The ⋮ of the Recents tab. */
@Composable
internal fun RecentsOverflowMenu(
    onHistoryClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onLibraryUpdate: () -> Unit,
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
            OverflowItem(
                label = stringResource(R.string.recents_history),
                icon = ImageVector.vectorResource(R.drawable.ic_history_24dp),
                onClick = { pick(onHistoryClick) },
            )
            OverflowItem(
                label = stringResource(R.string.recents_download_queue),
                icon = ImageVector.vectorResource(R.drawable.ic_file_download_24dp),
                onClick = { pick(onDownloadsClick) },
            )
            TachiDivider()
            OverflowItem(
                label = stringResource(R.string.recents_update_library),
                icon = Icons.Default.Refresh,
                onClick = { pick(onLibraryUpdate) },
            )
        }
    }
}

@Composable
private fun OverflowItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(text = label) },
        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
        onClick = onClick,
    )
}
