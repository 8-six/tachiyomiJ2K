package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val CoverStart = 8.dp
private val CoverGap = 12.dp
private const val TITLE_LINES = 2

/**
 * A work in a list, as J2K's `manga_list_item`: its small [cover], the [title] and a second line. It draws no card, so
 * a list adds [tachiCardRow] to its [modifier]. The title names the work, so [cover] needs no description.
 */
@Suppress("LongParameterList") // The cover, the title, the two optional slots of a row and its color while picked.
@Composable
fun TachiWorkRow(
    title: String,
    cover: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    containerColor: Color = Color.Transparent,
) {
    TachiListItem(
        modifier = modifier,
        supportingContent = supportingContent,
        leadingContent = {
            Box(
                modifier = Modifier.padding(vertical = TachiTokens.Spacing).size(TachiTokens.SmallCover),
                propagateMinConstraints = true,
            ) {
                cover()
            }
        },
        trailingContent = trailingContent,
        colors = ListItemDefaults.colors(containerColor = containerColor),
        startEdge = scaled(CoverStart),
        leadingGap = scaled(CoverGap),
        textVerticalPadding = TachiTokens.Spacing,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
