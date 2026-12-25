package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val width = (maxWidth / count).coerceAtLeast(TachiTokens.TouchTarget)

            Row(modifier = Modifier.fadesAtEdges(scroll).horizontalScroll(scroll)) {
                repeat(count) { index ->
                    Box(modifier = Modifier.width(width), contentAlignment = Alignment.Center) { shortcut(index) }
                }
            }
        }
    }
}
