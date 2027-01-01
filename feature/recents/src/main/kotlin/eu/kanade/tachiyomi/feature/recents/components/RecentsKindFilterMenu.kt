package eu.kanade.tachiyomi.feature.recents.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuChoice
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter

/** The filter of a page that only has the type to choose. */
@Composable
internal fun RecentsKindFilterMenu(
    selected: RecentsKindFilter,
    onPick: (RecentsKindFilter) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        RecentsFilterButton(
            active = if (selected == RecentsKindFilter.ALL) null else stringResource(selected.label()),
            onClick = { isOpen = true },
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            RecentsKindItems(
                selected = selected,
                onPick = { kind ->
                    isOpen = false
                    onPick(kind)
                },
            )
        }
    }
}

@Composable
internal fun RecentsKindItems(
    selected: RecentsKindFilter,
    onPick: (RecentsKindFilter) -> Unit,
) {
    RecentsKindFilter.entries.forEach { kind ->
        TachiMenuChoice(
            label = stringResource(kind.label()),
            isSelected = kind == selected,
            onClick = { onPick(kind) },
        )
    }
}

@StringRes
internal fun RecentsKindFilter.label(): Int =
    when (this) {
        RecentsKindFilter.ALL -> R.string.recents_kind_all
        RecentsKindFilter.MANGA -> R.string.recents_kind_manga
        RecentsKindFilter.NOVEL -> R.string.recents_kind_novel
    }
