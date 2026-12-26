package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

// J2K's Theme.TextAppearance.Chip.
internal val ChipTextSize = 13.sp

/** The text style every chip reads its label with, as J2K's Theme.TextAppearance.Chip. */
@Composable
internal fun ProvideChipLabelStyle(content: @Composable () -> Unit) {
    ProvideTextStyle(
        value = MaterialTheme.typography.labelLarge.copy(fontSize = ChipTextSize),
        content = content,
    )
}

/** The app's filter chip. A [isQuiet] one has no outline, for a second row under a row of chips. */
@Composable
fun TachiFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isQuiet: Boolean = false,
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
        border = if (isQuiet) null else FilterChipDefaults.filterChipBorder(enabled = true, selected = selected),
    )
}

/** A filter chip around a [label] and icons of its own, such as a chip that opens a menu. */
@Suppress("LongParameterList") // The parts of Material's chip that screens change.
@Composable
fun TachiFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected),
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { ProvideChipLabelStyle(content = label) },
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        colors = colors,
        border = border,
    )
}
