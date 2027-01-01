package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val CountGap = 12.dp
private val ActionEdge = 4.dp
private val BarHeight = 4.dp

/**
 * What goes on right now, in one line on top of a [TachiDrawer]: the [text], which is cut before its [count] is, and
 * one [action]. The [bar] under it runs from edge to edge, and its room stays when there is none, so the strip keeps
 * its height as work starts and ends.
 */
@Composable
fun TachiActivityStrip(
    text: String,
    modifier: Modifier = Modifier,
    count: String? = null,
    bar: (@Composable () -> Unit)? = null,
    action: @Composable () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .padding(start = TachiTokens.ListHorizontalMargin, end = scaled(ActionEdge)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = scaled(CountGap)),
            )

            if (count != null) {
                Text(
                    text = count,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            action()
        }

        Box(modifier = Modifier.fillMaxWidth().height(BarHeight)) { bar?.invoke() }
    }
}
