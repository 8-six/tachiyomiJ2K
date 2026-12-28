package eu.kanade.tachiyomi.feature.recents.components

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
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val RowStart = 8.dp
private val RowEnd = 4.dp
private val CoverGap = 12.dp
private val CoverRoom = 6.dp
private const val READ_ALPHA = 0.5f

/** A work in the lists of Recents: its [cover], the [title] and one [line]. It fades once it [isRead]. */
@Suppress("LongParameterList") // The parts of the row and what is at its end.
@Composable
internal fun RecentsWorkRow(
    title: String,
    line: String,
    cover: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isRead: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = scaled(RowStart), end = scaled(RowEnd)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).alpha(if (isRead) READ_ALPHA else 1f).padding(vertical = scaled(CoverRoom)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cover()
            Column(modifier = Modifier.padding(horizontal = scaled(CoverGap))) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        trailing()
    }
}

/** A line under the work of a [RecentsWorkRow], where the text of that row starts. */
@Composable
internal fun RecentsChildRow(
    line: String,
    modifier: Modifier = Modifier,
    isRead: Boolean = false,
    isAction: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = scaled(RowStart) + RowCoverSize.width + scaled(CoverGap), end = scaled(RowEnd)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = line,
            style = MaterialTheme.typography.bodySmall,
            color = if (isAction) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).alpha(if (isRead) READ_ALPHA else 1f).padding(end = scaled(CoverGap)),
        )
        trailing()
    }
}
