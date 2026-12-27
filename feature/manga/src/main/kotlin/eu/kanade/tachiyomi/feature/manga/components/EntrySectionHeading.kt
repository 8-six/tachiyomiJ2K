package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText

/** The title of a block of the details page, the suggestions and the chapters alike, with its [action] at the end. */
@Composable
internal fun EntrySectionHeading(
    text: String,
    modifier: Modifier = Modifier,
    /** A title with controls beside it is larger and in the text's own color. */
    isMajor: Boolean = false,
    action: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.control)
                .padding(start = scaled(SuggestionRowEdge), end = scaled(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isMajor) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        } else {
            TachiHeadingText(text = text, modifier = Modifier.weight(1f))
        }

        action()
    }
}
