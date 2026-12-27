package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing

/**
 * A setting on a card of [TachiCardGroups] that opens something: its name over the [value] in use, and an [icon] that
 * points down for a dialog and forward for another screen.
 */
@Suppress("LongParameterList") // The two texts of the row, its click and the icon.
@Composable
fun TachiValueRow(
    label: String,
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.DropdownList,
    icon: ImageVector = Icons.Default.KeyboardArrowDown,
) {
    TachiListItem(
        modifier = modifier.clickable(role = role, onClick = onClick),
        supportingContent = value?.let { text -> { Text(text = text) } },
        trailingContent = { Icon(imageVector = icon, contentDescription = null) },
        colors = tachiItemColors(),
        textVerticalPadding = LocalTachiSpacing.current.itemVertical,
    ) {
        Text(text = label)
    }
}

/** A [TachiValueRow] that picks one of [options] in a [TachiChoiceDialog], for a setting inside a sheet. */
@Suppress("UnstableCollections", "LongParameterList") // The labels are built once per change of the row's setting.
@Composable
fun TachiChoiceRow(
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    TachiValueRow(
        label = label,
        value = options.getOrNull(selected),
        onClick = { isOpen = true },
        modifier = modifier,
    )

    if (isOpen) {
        TachiChoiceDialog(
            title = label,
            options = options,
            selected = selected,
            onSelect = { index ->
                isOpen = false
                onSelect(index)
            },
            onDismiss = { isOpen = false },
        )
    }
}
