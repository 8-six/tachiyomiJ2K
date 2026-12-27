package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.reader.shared.R
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide

// Turned a quarter, the skip icon points up in the vertical bar, as in J2K.
private const val VERTICAL_ICON_DEGREES = 90f

/** The end of a progress bar that opens the chapter before or after the open one. */
@Composable
fun ReaderChapterButton(
    side: TransitionSide,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isVertical: Boolean = false,
) {
    val isNext = side == TransitionSide.NEXT

    ReaderSegmentButton(
        painter =
            painterResource(
                if (isNext) R.drawable.ic_reader_skip_next_24dp else R.drawable.ic_reader_skip_previous_24dp,
            ),
        label = stringResource(if (isNext) R.string.reader_next_chapter else R.string.reader_previous_chapter),
        onClick = onClick,
        modifier = modifier.size(ReaderSegmentSize),
        isEnabled = isEnabled,
        shape = readerSegmentShape(isFirst = !isNext, isLast = isNext, isVertical = isVertical),
        iconModifier = if (isVertical) Modifier.rotate(VERTICAL_ICON_DEGREES) else Modifier,
    )
}
