package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.currentPageLabel

const val MANGA_READER_VERTICAL_BAR_TAG = "manga_reader_vertical_bar"

/** Below this height J2K keeps the horizontal seekbar, as in split screen. */
internal val VERTICAL_BAR_MIN_SPACE: Dp = 300.dp

/** J2K's shortest vertical bar. */
internal val VERTICAL_BAR_MIN_HEIGHT: Dp = 200.dp

private const val ICON_QUARTER_TURN = 90f
private const val PERCENT = 100

/** The vertical bar's height: [percent] of the space between the top and bottom bars, never under J2K's minimum. */
internal fun verticalBarHeight(
    space: Dp,
    percent: Int,
): Dp = (space * percent / PERCENT).coerceAtLeast(VERTICAL_BAR_MIN_HEIGHT)

/** J2K's vertical seekbar: previous chapter on top, the pages top to bottom, next chapter below. */
@Composable
internal fun VerticalPageBar(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    // A chapter that failed can still be left for the ones around it.
    val isReady = !state.isLoading

    Surface(
        modifier = modifier.testTag(MANGA_READER_VERTICAL_BAR_TAG),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChapterButton(
                painter = painterResource(R.drawable.ic_skip_previous_24dp),
                description = stringResource(R.string.manga_reader_previous_chapter),
                isEnabled = isReady && state.hasPreviousChapter,
                onClick = { onEvent(MangaReaderEvent.PreviousChapterRequested) },
                // The round button turned a quarter points the skip icon up, as J2K's vertical bar does.
                modifier = Modifier.rotate(ICON_QUARTER_TURN),
            )
            Text(
                text = state.currentPageLabel.takeIf { state.pages.isNotEmpty() }.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
            )
            VerticalPageSlider(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
            Text(
                text =
                    state.pages.size
                        .takeIf { size -> size > 0 }
                        ?.toString()
                        .orEmpty(),
                style = MaterialTheme.typography.labelMedium,
            )
            ChapterButton(
                painter = painterResource(R.drawable.ic_skip_next_24dp),
                description = stringResource(R.string.manga_reader_next_chapter),
                isEnabled = isReady && state.hasNextChapter,
                onClick = { onEvent(MangaReaderEvent.NextChapterRequested) },
                modifier = Modifier.rotate(ICON_QUARTER_TURN),
            )
        }
    }
}
