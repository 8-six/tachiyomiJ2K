package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges

/** The row of [count] shortcuts under the progress. They share its width, and scroll sideways once they do not fit. */
@Composable
fun ReaderShortcutBar(
    count: Int,
    modifier: Modifier = Modifier,
    shortcut: @Composable (index: Int) -> Unit,
) {
    val scroll = rememberScrollState()

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isFitting = TachiTokens.TouchTarget * count + ReaderSegmentGap * (count - 1) <= maxWidth

        Row(
            modifier = if (isFitting) Modifier else Modifier.fadesAtEdges(scroll).horizontalScroll(scroll),
            horizontalArrangement = Arrangement.spacedBy(ReaderSegmentGap),
        ) {
            repeat(count) { index ->
                val shape = readerSegmentShape(isFirst = index == 0, isLast = index == count - 1)
                val width = if (isFitting) Modifier.weight(1f) else Modifier.width(TachiTokens.TouchTarget)

                Box(modifier = width.clip(shape)) { shortcut(index) }
            }
        }
    }
}
