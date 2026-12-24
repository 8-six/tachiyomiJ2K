package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiRadioRow
import eu.kanade.tachiyomi.core.ui.components.TachiRowStyle
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchRow

private val RowEdge = 24.dp
private val RowHeight = 56.dp
private val RowGap = 16.dp

/** A J2K sheet switch row; the whole row toggles. */
@Composable
internal fun RecentsSheetSwitchRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    TachiSwitchRow(
        isChecked = isChecked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        style =
            TachiRowStyle(
                edge = LocalTachiSpacing.current.scaled(RowEdge),
                gap = LocalTachiSpacing.current.scaled(RowGap),
                minHeight = RowHeight,
                vertical = LocalTachiSpacing.current.scaled(8.dp),
            ),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A J2K sheet radio row; the whole row picks the option. */
@Composable
internal fun RecentsSheetRadioRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiRadioRow(
        isSelected = isSelected,
        onClick = onClick,
        modifier = modifier,
        style =
            TachiRowStyle(
                edge = LocalTachiSpacing.current.scaled(RowEdge),
                gap = LocalTachiSpacing.current.scaled(RowGap),
                minHeight = RowHeight,
            ),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** The small primary title over a group of sheet rows. */
@Composable
internal fun RecentsSheetTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val edge = LocalTachiSpacing.current.scaled(RowEdge)
    val top = LocalTachiSpacing.current.scaled(16.dp)
    val bottom = LocalTachiSpacing.current.scaled(4.dp)

    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .padding(start = edge, end = edge, top = top, bottom = bottom)
                .semantics { heading() },
    )
}
