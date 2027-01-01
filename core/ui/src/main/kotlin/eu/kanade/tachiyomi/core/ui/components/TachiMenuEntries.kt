package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState

/**
 * An entry of a menu that does something. One that removes for good [isDestructive]: it stands last, under a
 * [TachiMenuDivider], in the color of an error.
 */
@Suppress("LongParameterList") // What an entry can be.
@Composable
fun TachiMenuAction(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isDestructive: Boolean = false,
) {
    val isMarked = isDestructive && isEnabled

    TachiMenuItem(
        text = { Text(text = label, color = if (isMarked) MaterialTheme.colorScheme.error else Color.Unspecified) },
        leadingIcon = {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = if (isMarked) MaterialTheme.colorScheme.error else LocalContentColor.current,
            )
        },
        enabled = isEnabled,
        onClick = onClick,
        modifier = modifier,
    )
}

/** One of the values a menu chooses from: the picked one is tinted and checked. */
@Composable
fun TachiMenuChoice(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
) {
    TachiMenuItem(
        text = { Text(text = label) },
        leadingIcon = icon?.let { painter -> { Icon(painter = painter, contentDescription = null) } },
        trailingIcon =
            if (isSelected) {
                { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
            } else {
                null
            },
        isSelected = isSelected,
        onClick = onClick,
        modifier =
            modifier.semantics {
                role = Role.RadioButton
                selected = isSelected
            },
    )
}

/** An entry of a menu that turns something on or off. The menu stays open, so what changes is seen behind it. */
@Composable
fun TachiMenuCheck(
    label: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
) {
    TachiMenuItem(
        text = { Text(text = label) },
        leadingIcon = icon?.let { painter -> { Icon(painter = painter, contentDescription = null) } },
        trailingIcon = { TachiCheckbox(checked = isChecked) },
        onClick = { onChange(!isChecked) },
        modifier =
            modifier.semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(isChecked)
            },
    )
}
