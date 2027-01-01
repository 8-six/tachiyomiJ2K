package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private const val CAPTION_LINES = 2
private val CaptionGap = 4.dp

/**
 * The title under a cover, in up to [titleLines] lines. As in J2K, the [author] shows only when the title fits on one
 * of them, so the two never take more room than a long title.
 */
@Composable
fun CoverCaption(
    title: String,
    modifier: Modifier = Modifier,
    author: String? = null,
    titleLines: Int = CAPTION_LINES,
) {
    Layout(
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = titleLines,
                overflow = TextOverflow.Ellipsis,
            )

            if (author != null) {
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier = modifier.padding(top = scaled(CaptionGap)),
    ) { measurables, constraints ->
        // The baselines tell whether the title fits on one line without a second composition.
        val loose = constraints.copy(minHeight = 0)
        val titlePlaceable = measurables.first().measure(loose)
        val isOneLine = titlePlaceable[FirstBaseline] == titlePlaceable[LastBaseline]
        val authorPlaceable = measurables.getOrNull(1)?.takeIf { isOneLine }?.measure(loose)
        val height = titlePlaceable.height + (authorPlaceable?.height ?: 0)

        layout(constraints.maxWidth, height) {
            titlePlaceable.place(x = 0, y = 0)
            authorPlaceable?.place(x = 0, y = titlePlaceable.height)
        }
    }
}
