package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuLabel
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.core.ui.R as UiR

private val FormatEdge = 12.dp
private val FormatGap = 4.dp

/** What a long press on the title of [section] offers. [layout] is the format the category is drawn in. */
@Suppress("LongParameterList") // One callback per row of the menu.
@Composable
internal fun LibrarySectionMenu(
    section: LibrarySection,
    layout: LibraryLayout,
    onLayoutPick: (LibraryLayout) -> Unit,
    onUpdate: (() -> Unit)?,
    onSelect: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val pick = { action: () -> Unit ->
        onDismiss()
        action()
    }

    TachiDropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        TachiMenuLabel(text = librarySectionHeaderTitle(section.key, section.title))
        Row(
            modifier = Modifier.selectableGroup().padding(horizontal = scaled(FormatEdge)),
            horizontalArrangement = Arrangement.spacedBy(scaled(FormatGap)),
        ) {
            LibraryFormat.entries.forEach { format ->
                FormatButton(
                    format = format,
                    isSelected = format == layout.format,
                    onClick = { pick { onLayoutPick(format.layout) } },
                )
            }
        }

        if (onUpdate != null || onSelect != null || onEdit != null) TachiMenuDivider()

        onUpdate?.let { update ->
            LibraryMenuItem(
                label = stringResource(R.string.library_update),
                icon = R.drawable.ic_sync_24dp,
                onClick = { pick(update) },
            )
        }

        onSelect?.let { select ->
            LibraryMenuItem(
                label = stringResource(R.string.library_select),
                icon = UiR.drawable.ic_select_all_24dp,
                onClick = { pick(select) },
            )
        }

        onEdit?.let { edit ->
            LibraryMenuItem(
                label = stringResource(UiR.string.ui_edit),
                icon = R.drawable.ic_edit_24dp,
                onClick = { pick(edit) },
            )
        }
    }
}

@Composable
private fun FormatButton(
    format: LibraryFormat,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier =
            Modifier
                .size(TachiTokens.TouchTarget)
                .clip(MaterialTheme.shapes.medium)
                .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(format.icon),
            contentDescription = stringResource(format.label),
            tint = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}
