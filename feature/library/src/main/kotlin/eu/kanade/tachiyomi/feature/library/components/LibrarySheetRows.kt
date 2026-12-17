package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal val SheetRowEdge = 24.dp
private val RowHeight = 56.dp
private val RowGap = 16.dp

/** A J2K sheet radio row; the whole row picks the option. */
@Composable
internal fun LibrarySheetRadioRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowHeight)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = SheetRowEdge),
        horizontalArrangement = Arrangement.spacedBy(RowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * A J2K sheet switch row; the whole row toggles. [subtitle] explains the option, or why it is off
 * when [isEnabled] is false.
 */
@Composable
internal fun LibrarySheetSwitchRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    isEnabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowHeight)
                .toggleable(value = isChecked, enabled = isEnabled, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(horizontal = SheetRowEdge, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(RowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isEnabled) colors.onSurface else colors.onSurface.copy(alpha = DISABLED_ALPHA),
            )
            subtitle?.let { text ->
                Text(text = text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }

        Switch(checked = isChecked, onCheckedChange = null, enabled = isEnabled)
    }
}

private const val DISABLED_ALPHA = 0.38f
