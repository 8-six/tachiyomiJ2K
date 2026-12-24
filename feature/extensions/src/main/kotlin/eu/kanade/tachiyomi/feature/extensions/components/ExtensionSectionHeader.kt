package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSection
import eu.kanade.tachiyomi.feature.extensions.state.InstalledOrder

const val EXTENSIONS_UPDATE_ALL_TAG = "extensions_update_all"
const val EXTENSIONS_SORT_TAG = "extensions_sort"

/** J2K's group header: the update count with Update all or Cancel, Installed with its sort menu, or the language. */
@Suppress("LongParameterList") // The group, whether it updates, and the actions of its two controls.
@Composable
internal fun ExtensionSectionHeader(
    section: ExtensionSection,
    isUpdating: Boolean,
    onUpdateAll: () -> Unit,
    onUpdatesCancel: () -> Unit,
    onOrderPick: (InstalledOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = TachiTokens.ListHorizontalMargin, end = 4.dp),
    ) {
        Text(
            text = title(section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )

        when (section) {
            is ExtensionSection.Updates -> {
                TachiTextButton(
                    onClick = if (isUpdating) onUpdatesCancel else onUpdateAll,
                    modifier = Modifier.testTag(EXTENSIONS_UPDATE_ALL_TAG),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (isUpdating) R.string.extensions_cancel else R.string.extensions_update_all,
                            ),
                    )
                }
            }

            is ExtensionSection.Installed -> {
                SortMenu(order = section.order, onOrderPick = onOrderPick)
            }

            is ExtensionSection.Available -> {}
        }
    }
}

@Composable
private fun title(section: ExtensionSection): String =
    when (section) {
        is ExtensionSection.Updates -> {
            pluralStringResource(
                id = R.plurals.extensions_updates_pending,
                count = section.items.size,
                section.items.size,
            )
        }

        is ExtensionSection.Installed -> {
            stringResource(R.string.extensions_installed)
        }

        is ExtensionSection.Available -> {
            languageLabel(section.lang, LocalConfiguration.current.locales[0])
        }
    }

@Composable
private fun SortMenu(
    order: InstalledOrder,
    onOrderPick: (InstalledOrder) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = ImageVector.vectorResource(R.drawable.ic_sort_24dp),
            contentDescription = stringResource(R.string.extensions_sort_by),
            onClick = { isOpen = true },
            modifier = Modifier.testTag(EXTENSIONS_SORT_TAG),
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
