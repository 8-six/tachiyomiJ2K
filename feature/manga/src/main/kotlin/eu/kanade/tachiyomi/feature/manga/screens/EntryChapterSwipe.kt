package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import kotlinx.coroutines.launch

internal const val CHAPTER_SWIPE_BACKGROUND_TAG = "chapter_swipe_background"

private val SwipeIconPadding = 24.dp

/**
 * J2K's chapter swipes: toward the end toggles the bookmark, toward the start toggles read. The layout
 * direction mirrors both in a right-to-left language. The row slides back once the action runs.
 */
@Composable
internal fun SwipeableChapterRow(
    chapter: EntryChapterRow,
    isEnabled: Boolean,
    onEvent: (EntryChapterEvent) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val swipeState = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        gesturesEnabled = isEnabled,
        onDismiss = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> onEvent(EntryChapterEvent.BookmarkToggled(chapter.path))
                SwipeToDismissBoxValue.EndToStart -> onEvent(EntryChapterEvent.ReadToggled(chapter.path))
                SwipeToDismissBoxValue.Settled -> Unit
            }

            scope.launch { swipeState.reset() }
        },
        backgroundContent = {
            // Only a row off its place shows it: at rest it would show through while the row fades in.
            if (swipeState.dismissDirection != SwipeToDismissBoxValue.Settled) {
                SwipeBackground(chapter = chapter, direction = swipeState.dismissDirection)
            }
        },
    ) {
        content()
    }
}

@Composable
private fun SwipeBackground(
    chapter: EntryChapterRow,
    direction: SwipeToDismissBoxValue,
) {
    val icon =
        when (direction) {
            SwipeToDismissBoxValue.StartToEnd -> {
                if (chapter.isBookmarked) R.drawable.ic_bookmark_off_24dp else R.drawable.ic_bookmark_24dp
            }

            SwipeToDismissBoxValue.EndToStart -> {
                if (chapter.isRead) R.drawable.ic_eye_off_24dp else R.drawable.ic_done_all_24dp
            }

            SwipeToDismissBoxValue.Settled -> {
                null
            }
        }

    Box(
        modifier =
            Modifier
                .testTag(CHAPTER_SWIPE_BACKGROUND_TAG)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment =
            if (direction == SwipeToDismissBoxValue.EndToStart) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        icon?.let { res ->
            Icon(
                painter = painterResource(res),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = SwipeIconPadding),
            )
        }
    }
}
