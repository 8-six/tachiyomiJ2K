package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun TachiInputChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InputChip(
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
        modifier = modifier,
    )
}

/** An input chip around a [label] and a trailing icon of its own, such as the cross that removes it. */
@NonRestartableComposable
@Composable
fun TachiInputChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    InputChip(
        selected = selected,
        onClick = onClick,
        label = { ProvideChipLabelStyle(content = label) },
        modifier = modifier,
        trailingIcon = trailingIcon,
    )
}
