package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter

/** The J2K novel build's Recents chip row: everything, manga only or novels only. */
@Composable
internal fun RecentsKindChips(
    selected: RecentsKindFilter,
    onSelect: (RecentsKindFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()

    Row(
        modifier =
            modifier
                .fadesAtEdges(scroll)
                .horizontalScroll(scroll)
                .padding(horizontal = LocalTachiSpacing.current.scaled(16.dp)),
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
    ) {
        RecentsKindFilter.entries.forEach { filter ->
            TachiFilterChip(
                label = stringResource(filter.labelRes()),
                selected = filter == selected,
                onClick = { onSelect(filter) },
                isQuiet = true,
            )
        }
    }
}

/** The chips of a mode that shares [header]: while it loads they stay as the last mode left them. */
@Composable
internal fun SharedRecentsKindChips(
    header: RecentsHeaderState,
    isLoading: Boolean,
    hasNovels: Boolean,
    selected: RecentsKindFilter,
    onSelect: (RecentsKindFilter) -> Unit,
) {
    val loaded = selected.takeIf { hasNovels }

    SideEffect(isLoading, loaded) {
        if (!isLoading) header.kindFilter = loaded
    }

    val shown = if (isLoading) header.kindFilter else loaded

    if (shown != null) {
        RecentsKindChips(
            selected = shown,
            onSelect = onSelect,
            modifier = Modifier.padding(vertical = LocalTachiSpacing.current.scaled(4.dp)),
        )
    }
}

private fun RecentsKindFilter.labelRes(): Int =
    when (this) {
        RecentsKindFilter.ALL -> R.string.recents_kind_all
        RecentsKindFilter.MANGA -> R.string.recents_kind_manga
        RecentsKindFilter.NOVEL -> R.string.recents_kind_novel
    }
