package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText

/** The title of a block of the details page, the suggestions and the chapters alike, with its [action] at the end. */
@Composable
internal fun EntrySectionHeading(
    text: String,
    modifier: Modifier = Modifier,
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
        TachiHeadingText(text = text, modifier = Modifier.weight(1f))
        action()
    }
}
