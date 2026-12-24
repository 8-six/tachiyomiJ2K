package eu.kanade.tachiyomi.feature.tracking.components

import android.content.ClipData
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import kotlinx.coroutines.launch
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKER_MENU_TAG = "tracker_menu_"

/** J2K's overflow menu of a linked tracker. */
@Composable
internal fun TrackerMenu(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
    onOpenBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.tracking_options),
            onClick = { isOpen = true },
            modifier = Modifier.testTag(TRACKER_MENU_TAG + item.syncId),
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (entry.url.isNotBlank()) {
                LinkItems(url = entry.url, onClose = { isOpen = false }, onOpenBrowser = onOpenBrowser)
            }

            if (item.isPrivateSupported) {
                PrivacyItem(
                    isPrivate = entry.isPrivate,
                    onClick = {
                        isOpen = false
                        onEvent(TrackingSheetEvent.PrivateToggled(item.syncId))
                    },
                )
            }

            TrackingMenuItem(
                label = R.string.tracking_remove,
                icon = rememberVectorPainter(Icons.Filled.Delete),
                onClick = {
                    isOpen = false
                    onEvent(TrackingSheetEvent.RemoveClicked(item.syncId))
                },
            )
        }
    }
}

@Composable
private fun ColumnScope.LinkItems(
    url: String,
    onClose: () -> Unit,
    onOpenBrowser: () -> Unit,
) {
    val uriHandler = rememberLinkHandler()
    val copy = rememberCopy()

    TrackingMenuItem(
        label = R.string.tracking_open_in_browser,
        icon = painterResource(R.drawable.ic_open_in_webview_24dp),
        onClick = {
            onClose()
            onOpenBrowser()
            uriHandler.openUri(url)
        },
    )
    TrackingMenuItem(
        label = R.string.tracking_copy_link,
        icon = painterResource(R.drawable.ic_content_copy_24dp),
        onClick = {
            onClose()
            copy(url)
        },
    )
}

@Composable
private fun PrivacyItem(
    isPrivate: Boolean,
    onClick: () -> Unit,
) {
    if (isPrivate) {
        TrackingMenuItem(
            label = R.string.tracking_track_publicly,
            icon = painterResource(UiR.drawable.ic_language_24dp),
            onClick = onClick,
        )
    } else {
        TrackingMenuItem(
            label = R.string.tracking_track_privately,
            icon = painterResource(R.drawable.ic_public_off_24dp),
            onClick = onClick,
        )
    }
}

/** An entry of the sheet's menus. */
@Composable
internal fun TrackingMenuItem(
    label: Int,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiMenuItem(
        text = { Text(text = stringResource(label)) },
        onClick = onClick,
        modifier = modifier,
        leadingIcon = { Icon(painter = icon, contentDescription = null) },
    )
}

@Composable
internal fun rememberCopy(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    return remember(clipboard, scope) {
        { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(text, text))) } }
    }
}
