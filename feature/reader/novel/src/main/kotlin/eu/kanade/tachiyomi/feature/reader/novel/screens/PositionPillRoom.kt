package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing

/** The place stands under the text, not over it. Only the drawing ends there: touches still reach the list. */
internal fun Modifier.drawnAbove(room: Dp): Modifier =
    drawWithContent {
        clipRect(bottom = size.height - room.toPx()) { this@drawWithContent.drawContent() }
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
