package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors

/** A plain summary or detail line, as a card row of a migration group. */
@Composable
internal fun MigrationSummaryRow(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle? = null,
) {
    TachiListItem(
        colors = tachiItemColors(),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = style ?: MaterialTheme.typography.bodyLarge,
            color = color,
        )
    }
}
