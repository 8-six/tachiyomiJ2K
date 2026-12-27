package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChapterButton
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSegmentGap
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSegmentSize
import eu.kanade.tachiyomi.feature.reader.shared.components.readerSegmentShape

const val MANGA_READER_VERTICAL_BAR_TAG = "manga_reader_vertical_bar"

/** Below this height J2K keeps the horizontal seekbar, as in split screen. */
internal val VERTICAL_BAR_MIN_SPACE: Dp = 300.dp

/** J2K's shortest vertical bar. */
internal val VERTICAL_BAR_MIN_HEIGHT: Dp = 200.dp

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
    val progress = state.progress()

    Column(
        modifier = modifier.testTag(MANGA_READER_VERTICAL_BAR_TAG).width(ReaderSegmentSize),
        verticalArrangement = Arrangement.spacedBy(ReaderSegmentGap),
    ) {
        ReaderChapterButton(
            side = TransitionSide.PREVIOUS,
            isEnabled = progress.hasPreviousChapter,
            onClick = { onEvent(TransitionSide.PREVIOUS.openEvent()) },
            isVertical = true,
        )
        Surface(
            modifier = Modifier.weight(1f),
            shape = readerSegmentShape(isFirst = false, isLast = false, isVertical = true),
            color = tachiCardColor(),
        ) {
            VerticalTrack(state = state, onEvent = onEvent)
        }

        ReaderChapterButton(
            side = TransitionSide.NEXT,
            isEnabled = progress.hasNextChapter,
            onClick = { onEvent(TransitionSide.NEXT.openEvent()) },
            isVertical = true,
        )
    }
}

@Composable
private fun VerticalTrack(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val progress = state.progress()

    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = spacing.small),
        verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TrackLabel(text = progress.position)
        VerticalPageSlider(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
        TrackLabel(text = progress.total)
    }
}

// The slider says both numbers.
@Composable
private fun TrackLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.clearAndSetSemantics {},
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
    )
}
