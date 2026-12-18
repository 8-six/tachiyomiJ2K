package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** A filter chip that opens a menu under it, as J2K's spinner chips; [menu] gets a way to close it. */
@Composable
internal fun StatsMenuChip(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    menu: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        FilterChip(
            selected = isSelected,
            onClick = { isOpen = true },
            label = { Text(text = label) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
        )
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) { menu { isOpen = false } }
    }
}
