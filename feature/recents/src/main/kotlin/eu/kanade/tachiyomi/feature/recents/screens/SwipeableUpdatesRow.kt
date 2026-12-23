package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRow
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowAction
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowBody
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowStyle
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsWorkDownloads
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesItem

internal const val UPDATES_SWIPE_BACKGROUND_TAG = "updates_swipe_background"

@Suppress("LongParameterList") // The date line and download states differ per row, so they are not in the style.
@Composable
internal fun SwipeableUpdatesRow(
    item: UpdatesItem,
    isExpanded: Boolean,
    style: UpdatesRowStyle,
    actions: UpdatesListActions,
    modifier: Modifier = Modifier,
    body: UpdatesRowBody = UpdatesRowBody.UpdateDate,
    downloads: RecentsWorkDownloads = RecentsWorkDownloads(),
) {
    val swipeState = rememberSwipeToDismissBoxState()

    // The row stays in the list after a read change, so the swipe springs back once it is handled.
    LaunchedEffect(item.chapter.isRead) { swipeState.reset() }

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) actions.onSwipe(item) },
        backgroundContent = {
            // Only a row off its place shows it: at rest it would show through while the row fades in.
            if (swipeState.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(
                    modifier =
                        Modifier
                            .testTag(UPDATES_SWIPE_BACKGROUND_TAG)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        imageVector = if (item.chapter.isRead) Icons.Default.Close else Icons.Default.Done,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(end = 24.dp),
                    )
                }
            }
        },
    ) {
        UpdatesRow(
            item = item,
            isExpanded = isExpanded,
            style = style,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            body = body,
            downloads = downloads,
            onAction = { action ->
                when (action) {
                    UpdatesRowAction.OpenWork -> {
                        actions.onWorkClick(item.work.key)
                    }

                    is UpdatesRowAction.OpenChapter -> {
                        actions.onChapterClick(item.work, action.chapterPath)
                    }

                    UpdatesRowAction.ToggleExpanded -> {
                        actions.onEvent(UpdatesEvent.ExpandToggled(item.key))
                    }

                    is UpdatesRowAction.Download -> {
                        val chapter = RecentsDownloadChapter(work = item.work.key, chapterPath = action.chapterPath)

                        actions.onEvent(UpdatesEvent.DownloadRequested(RecentsDownloadRequest(chapter, action.action)))
                    }
                }
            },
        )
    }
}
