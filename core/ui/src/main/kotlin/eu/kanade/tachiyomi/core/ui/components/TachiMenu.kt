package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val MenuCorner = 24.dp
private val MenuDividerInset = 16.dp
private val MenuDividerGap = 8.dp

/** The overflow menu surface: a tall rounded container, as the Chrome menu draws it. */
@Composable
fun TachiDropdownMenu(
    isExpanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = isExpanded,
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(MenuCorner),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = content,
    )
}

/** A hairline between two groups of menu items, inset from both edges. */
@Composable
fun TachiMenuDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = MenuDividerInset, vertical = MenuDividerGap),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
