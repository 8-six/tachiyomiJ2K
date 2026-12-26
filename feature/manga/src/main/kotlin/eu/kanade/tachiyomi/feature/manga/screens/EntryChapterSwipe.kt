package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeDirection
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow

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
    TachiSwipeRow(
        onSwipe = { direction ->
            when (direction) {
                TachiSwipeDirection.START_TO_END -> onEvent(EntryChapterEvent.BookmarkToggled(chapter.path))
                TachiSwipeDirection.END_TO_START -> onEvent(EntryChapterEvent.ReadToggled(chapter.path))
            }
        },
        modifier = modifier,
        isEnabled = isEnabled,
        isSpringingBack = true,
        background = { direction, _ -> SwipeBackground(chapter = chapter, direction = direction) },
        content = content,
    )
}

@Composable
private fun SwipeBackground(
    chapter: EntryChapterRow,
    direction: TachiSwipeDirection,
) {
    val icon =
        when (direction) {
            TachiSwipeDirection.START_TO_END -> {
                if (chapter.isBookmarked) R.drawable.ic_bookmark_off_24dp else R.drawable.ic_bookmark_24dp
            }

            TachiSwipeDirection.END_TO_START -> {
                if (chapter.isRead) R.drawable.ic_eye_off_24dp else R.drawable.ic_done_all_24dp
            }
        }

    Box(
        modifier =
            Modifier
                .testTag(CHAPTER_SWIPE_BACKGROUND_TAG)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment =
            if (direction == TachiSwipeDirection.END_TO_START) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = scaled(SwipeIconPadding)),
        )
    }
}
