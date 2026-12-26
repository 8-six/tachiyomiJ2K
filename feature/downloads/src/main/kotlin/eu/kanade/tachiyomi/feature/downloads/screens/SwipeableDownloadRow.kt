package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeDirection
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.downloads.components.DownloadChapterRow
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent

internal const val DOWNLOADS_SWIPE_BACKGROUND_TAG = "downloads_swipe_background"

private val SwipeIconPadding = 24.dp

/** A chapter that is not downloaded yet cancels when swiped away, as in J2K's queue. */
@Suppress("LongParameterList") // The row, its section, what it drags by and whether its source says the error.
@Composable
internal fun SwipeableDownloadRow(
    item: DownloadItem,
    kind: DownloadSectionKind,
    onEvent: (DownloadsEvent) -> Unit,
    modifier: Modifier = Modifier,
    isErrorShown: Boolean = true,
    handle: (@Composable () -> Unit)? = null,
) {
    TachiSwipeRow(
        onSwipe = { onEvent(DownloadsEvent.Cancel(item.key)) },
        modifier = modifier,
        background = { direction, _ ->
            val alignment =
                if (direction == TachiSwipeDirection.START_TO_END) Alignment.CenterStart else Alignment.CenterEnd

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
                    modifier = Modifier.padding(horizontal = scaled(SwipeIconPadding)),
                )
            }
        },
    ) {
        DownloadChapterRow(
            item = item,
            kind = kind,
            onEvent = onEvent,
            modifier = Modifier.background(tachiCardColor()),
            isErrorShown = isErrorShown,
            handle = handle,
        )
    }
}
