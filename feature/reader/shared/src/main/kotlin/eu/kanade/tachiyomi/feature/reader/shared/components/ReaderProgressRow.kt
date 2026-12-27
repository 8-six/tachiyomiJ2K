package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide

/** The chapter buttons around the chapter's [slider], with the place read at its left and the total at its right. */
@Composable
fun ReaderProgressRow(
    state: ReaderProgressState,
    onOpenChapter: (TransitionSide) -> Unit,
    modifier: Modifier = Modifier,
    slider: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ReaderSegmentGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReaderChapterButton(
            side = TransitionSide.PREVIOUS,
            isEnabled = state.hasPreviousChapter,
            onClick = { onOpenChapter(TransitionSide.PREVIOUS) },
        )
        Surface(
            modifier = Modifier.weight(1f).height(ReaderSegmentSize),
            shape = readerSegmentShape(isFirst = false, isLast = false),
            color = tachiCardColor(),
        ) {
            ProgressTrack(state = state, slider = slider)
        }

        ReaderChapterButton(
            side = TransitionSide.NEXT,
            isEnabled = state.hasNextChapter,
            onClick = { onOpenChapter(TransitionSide.NEXT) },
        )
    }
}

@Composable
private fun ProgressTrack(
    state: ReaderProgressState,
    modifier: Modifier = Modifier,
    slider: @Composable (Modifier) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier = modifier.padding(horizontal = spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            // The total holds the width of the widest place, so the slider keeps its length.
            ProgressLabel(text = state.total, modifier = Modifier.alpha(0f))
            ProgressLabel(text = state.position)
        }

        slider(Modifier.weight(1f))
        ProgressLabel(text = state.total)
    }
}

@Composable
private fun ProgressLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    // The slider says both numbers in one stop of the screen reader.
    Text(
        text = text,
        modifier = modifier.clearAndSetSemantics {},
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
    )
}
