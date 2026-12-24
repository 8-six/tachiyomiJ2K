package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.more.R

/** J2K's outlined chip that opens a menu under it; [menu] gets a way to close it. */
@Suppress("LongParameterList", "LongMethod") // One chip: icon, clear button and the menu it opens.
@Composable
internal fun StatsMenuChip(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    onClear: (() -> Unit)? = null,
    menu: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val content = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val container = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface

    Box(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TachiFilterChip(
                selected = isSelected,
                onClick = { isOpen = true },
                label = { Text(text = label, maxLines = 1) },
                leadingIcon =
                    iconRes?.let { res ->
                        {
                            Icon(
                                painter = painterResource(res),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = container,
                        labelColor = content,
                        iconColor = content,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.primary,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                        borderWidth = 1.dp,
                        selectedBorderWidth = 1.dp,
                    ),
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
            )

            if (onClear != null) {
                TachiTooltip(label = stringResource(R.string.stats_filter_clear)) {
                    TachiIconButton(
                        onClick = onClear,
                        modifier = Modifier.size(TachiTokens.TouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.stats_filter_clear),
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                }
            }
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) { menu { isOpen = false } }
    }
}
