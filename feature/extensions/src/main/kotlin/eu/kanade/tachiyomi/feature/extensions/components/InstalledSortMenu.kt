package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.InstalledOrder

/** J2K's order of the installed extensions, on the title of their group. */
@Composable
internal fun InstalledSortMenu(
    order: InstalledOrder,
    onOrderPick: (InstalledOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = ImageVector.vectorResource(R.drawable.ic_sort_24dp),
            contentDescription = stringResource(R.string.extensions_sort_by),
            onClick = { isOpen = true },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            InstalledOrder.entries.forEach { entry ->
                TachiMenuItem(
                    text = { Text(text = stringResource(entry.label())) },
                    leadingIcon = { TachiRadioButton(selected = entry == order) },
                    onClick = {
                        isOpen = false
                        onOrderPick(entry)
                    },
                )
            }
        }
    }
}

private fun InstalledOrder.label(): Int =
    when (this) {
        InstalledOrder.NAME -> R.string.extensions_order_name
        InstalledOrder.RECENTLY_UPDATED -> R.string.extensions_order_recently_updated
        InstalledOrder.RECENTLY_INSTALLED -> R.string.extensions_order_recently_installed
        InstalledOrder.LANGUAGE -> R.string.extensions_order_language
    }
