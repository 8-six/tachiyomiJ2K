package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private const val SIZE_STEP = 0.25f
private const val SMALLEST_SIZE = 10f

/**
 * The size at which each of [texts] fits [room] on one line: that of [style], or smaller, down to 10 sp. Labels side
 * by side share it, so a long one does not end up smaller than the others.
 */
@Suppress("UnstableCollections") // A few labels, compared by their text.
@Composable
fun fittingTextSize(
    texts: List<String>,
    room: Dp,
    style: TextStyle,
): TextUnit {
    val measurer = rememberTextMeasurer()
    val pixels = with(LocalDensity.current) { room.toPx() }

    return remember(measurer, texts, style, pixels) {
        val fitting =
            generateSequence(style.fontSize.value) { size -> size - SIZE_STEP }
                .takeWhile { size -> size > SMALLEST_SIZE }
                .firstOrNull { size ->
                    val sized = style.copy(fontSize = size.sp)

                    texts.all { text ->
                        measurer.measure(text = text, style = sized, maxLines = 1).size.width <= pixels
                    }
                }

        (fitting ?: SMALLEST_SIZE).sp
    }
}
