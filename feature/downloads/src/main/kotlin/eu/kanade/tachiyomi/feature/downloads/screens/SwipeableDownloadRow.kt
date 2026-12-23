package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.downloads.components.DownloadChapterRow
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent

internal const val DOWNLOADS_SWIPE_BACKGROUND_TAG = "downloads_swipe_background"

private val SwipeIconPadding = 24.dp

/** A chapter that is not downloaded yet cancels when swiped away, as in J2K's queue. */
@Composable
internal fun SwipeableDownloadRow(
    item: DownloadItem,
    kind: DownloadSectionKind,
    onEvent: (DownloadsEvent) -> Unit,
    modifier: Modifier = Modifier,
    handle: (@Composable () -> Unit)? = null,
) {
    val swipeState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        onDismiss = { onEvent(DownloadsEvent.Cancel(item.key)) },
        backgroundContent = {
            val alignment =
                if (swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }

            // Only a row off its place shows it: at rest it would show through while the row fades in.
            if (swipeState.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(
                    modifier =
                        Modifier
                            .testTag(DOWNLOADS_SWIPE_BACKGROUND_TAG)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = alignment,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = SwipeIconPadding),
                    )
                }
            }
        },
    ) {
        DownloadChapterRow(
            item = item,
            kind = kind,
            onEvent = onEvent,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            handle = handle,
        )
    }
}
