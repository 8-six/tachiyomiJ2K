package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

/** The icon of a [TachiCompactRow]: of a source, an extension or a store. */
val TachiSourceIconSize = 32.dp

// The height of a chapter's row.
private val RowMinHeight = 56.dp
private val IconEdge = 10.dp
private val TextGap = 12.dp
private val TextRoom = 4.dp
private const val OFF_ALPHA = 0.5f

/**
 * A source, an extension, a store or a language in a list, as compact as a chapter: an icon, two lines and what can be
 * done at the end. A row without an [icon] starts at its text.
 */
@Suppress("LongParameterList") // The row's two texts and its slots.
@Composable
fun TachiCompactRow(
    title: String,
    summary: String,
    icon: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    isProblem: Boolean = false,
    isOff: Boolean = false,
    /** Where the icon starts. A row on the background starts at the cards' own margin. */
    iconEdge: Dp = scaled(IconEdge),
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val spacing = LocalTachiSpacing.current
    val dim = Modifier.alpha(if (isOff) OFF_ALPHA else 1f)
    val start = if (icon == null) TachiTokens.ListHorizontalMargin - scaled(TextGap) else iconEdge

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = spacing.scaled(RowMinHeight))
                .tachiIndent()
                .padding(start = start, end = spacing.trailingIconEdge),
    ) {
        if (icon != null) Box(modifier = dim, contentAlignment = Alignment.Center) { icon() }

        Column(
            verticalArrangement = Arrangement.Center,
            modifier =
                Modifier
                    .weight(1f)
                    .then(dim)
                    .padding(horizontal = spacing.scaled(TextGap), vertical = spacing.scaled(TextRoom)),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.run { if (isProblem) error else onSurfaceVariant },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        trailing()
    }
}
