package eu.kanade.tachiyomi.core.ui.components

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val HeaderEdge = 24.dp

// The room an icon button keeps around its icon, so the icon ends at the edge.
private val IconInset = 12.dp

/**
 * The title a bottom sheet opens with: every titled sheet opens with this or a tab row, never with a section label.
 * J2K's chip-only filter sheet and page-action list have no title of their own. It takes the small form, as J2K's
 * compact sheets do, and [actions] sit at its end, with a [navigation] button before the title where the sheet has
 * one. [edge] is the room at the side of its rows.
 */
@Composable
fun TachiSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    edge: Dp = scaled(HeaderEdge),
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val iconEdge = (edge - IconInset).coerceAtLeast(0.dp)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = if (navigation == null) edge else iconEdge, end = iconEdge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigation?.invoke()
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}
