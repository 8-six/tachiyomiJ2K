package eu.kanade.tachiyomi.feature.extensions.components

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
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.trailingIconEdge

internal val ExtensionIconSize = 32.dp

// The height of a chapter's row, which the lists of the Extensions tab share.
private val RowMinHeight = 56.dp
private val IconEdge = 10.dp
private val TextGap = 12.dp
private val TextRoom = 4.dp
private const val OFF_ALPHA = 0.5f

/** A row of the Extensions tab, as compact as a chapter's: an icon, two lines and what can be done at the end. */
@Suppress("LongParameterList") // The row's two texts and its slots.
@Composable
internal fun ExtensionListRow(
    title: String,
    summary: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isProblem: Boolean = false,
    isOff: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val spacing = LocalTachiSpacing.current
    val dim = Modifier.alpha(if (isOff) OFF_ALPHA else 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = spacing.scaled(RowMinHeight))
                .padding(start = spacing.scaled(IconEdge), end = spacing.trailingIconEdge),
    ) {
        Box(modifier = dim, contentAlignment = Alignment.Center) { icon() }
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
