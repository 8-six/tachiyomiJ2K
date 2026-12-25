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

private val HeaderEdge = 24.dp

// The room an icon button keeps around its icon, so the icon ends at the edge.
private val IconInset = 12.dp

/**
 * The title a bottom sheet opens with: every sheet starts with this or a tab row, never with a section label. It takes
 * the small form, as J2K's compact sheets do, and [actions] sit at its end. [edge] is the room at the side of its rows.
 */
@Composable
fun TachiSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    edge: Dp = HeaderEdge,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = edge, end = (edge - IconInset).coerceAtLeast(0.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}
