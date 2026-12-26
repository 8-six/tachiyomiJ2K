package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import kotlin.math.ceil
import kotlin.math.floor

private val FadeHeight = 24.dp

/**
 * The place stands under the text, not over it: the text fades into the [paper] above it, so no line is cut through.
 * Only the drawing ends there: touches still reach the list.
 */
internal fun Modifier.drawnAbove(
    room: Dp,
    paper: Color,
): Modifier =
    drawWithContent {
        // Whole pixels: the last row of a fade that ends between two was only half covered, and stood out as a line.
        val end = floor(size.height - room.toPx())
        val start = end - ceil(FadeHeight.toPx())

        clipRect(bottom = end) { this@drawWithContent.drawContent() }

        if (room > 0.dp) {
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors = listOf(paper.copy(alpha = 0f), paper),
                        startY = start,
                        endY = end,
                    ),
                topLeft = Offset(x = 0f, y = start),
                size = Size(width = size.width, height = end - start),
            )
        }
    }

internal fun PaddingValues.withRoomBelow(room: Dp): PaddingValues =
    PaddingValues(top = calculateTopPadding(), bottom = maxOf(a = calculateBottomPadding(), b = room))

/** The room of the page number under the page's last line: the pill and the gaps around it. */
@Composable
@ReadOnlyComposable
internal fun positionPillRoom(): Dp {
    val spacing = LocalTachiSpacing.current
    val line =
        with(LocalDensity.current) {
            MaterialTheme.typography.labelLarge.lineHeight
                .toDp()
        }

    return line + (spacing.extraSmall + spacing.small) * 2
}
