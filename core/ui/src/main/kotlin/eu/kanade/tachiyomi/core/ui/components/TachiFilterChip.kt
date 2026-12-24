package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

// J2K's Theme.TextAppearance.Chip.
internal val ChipTextSize = 13.sp

@Composable
fun TachiFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                // J2K's chips read a size under its buttons.
                style = MaterialTheme.typography.labelLarge.copy(fontSize = ChipTextSize),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier.height(FilterChipDefaults.Height),
    )
}
