package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import eu.kanade.tachiyomi.feature.recents.components.HistoryRow
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowAction
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowStyle
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsWorkDownloads
import eu.kanade.tachiyomi.feature.recents.state.historyChapter

internal const val HISTORY_SWIPE_BACKGROUND_TAG = "history_swipe_background"

@Suppress("LongParameterList") // The download states change on their own, so they are not part of the shared style.
@Composable
internal fun SwipeableHistoryRow(
    item: HistoryItem,
    isExpanded: Boolean,
    style: HistoryRowStyle,
    actions: HistoryListActions,
    modifier: Modifier = Modifier,
    downloads: RecentsWorkDownloads = RecentsWorkDownloads(),
) {
    val swipeState = rememberSwipeToDismissBoxState()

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
                            .testTag(HISTORY_SWIPE_BACKGROUND_TAG)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(end = 24.dp),
                    )
                }
            }
        },
    ) {
        HistoryRow(
            item = item,
            isExpanded = isExpanded,
            style = style,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            downloads = downloads,
            onAction = { action -> handleHistoryRowAction(item = item, action = action, actions = actions) },
        )
    }
}

private fun handleHistoryRowAction(
    item: HistoryItem,
    action: HistoryRowAction,
    actions: HistoryListActions,
) {
    when (action) {
        HistoryRowAction.OpenWork -> {
            actions.onWorkClick(item.work.key)
        }

        is HistoryRowAction.OpenChapter -> {
            actions.onChapterClick(item.work, action.chapterPath)
        }

        HistoryRowAction.Remove,
        HistoryRowAction.Reset,
        -> {
            val chapter = item.historyChapter

            actions.onResetClick(
                HistoryResetTarget(
                    work = item.work.key,
                    chapterPath = chapter.path,
                    chapterTitle = chapter.title,
                ),
            )
        }

        is HistoryRowAction.ResetChapter -> {
            actions.onResetClick(
                HistoryResetTarget(
                    work = item.work.key,
                    chapterPath = action.chapterPath,
                    chapterTitle = action.chapterTitle,
                ),
            )
        }

        HistoryRowAction.ToggleExpanded -> {
            actions.onEvent(HistoryEvent.ExpandToggled(item.key))
        }

        is HistoryRowAction.Download -> {
            val chapter = RecentsDownloadChapter(work = item.work.key, chapterPath = action.chapterPath)

            actions.onEvent(HistoryEvent.DownloadRequested(RecentsDownloadRequest(chapter, action.action)))
        }
    }
}
