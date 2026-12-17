package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter

/** The J2K novel build's Recents chip row: everything, manga only or novels only. */
@Composable
internal fun RecentsKindChips(
    selected: RecentsKindFilter,
    onSelect: (RecentsKindFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RecentsKindFilter.entries.forEach { filter ->
            TachiFilterChip(
                label = stringResource(filter.labelRes()),
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

private fun RecentsKindFilter.labelRes(): Int =
    when (this) {
        RecentsKindFilter.ALL -> R.string.recents_kind_all
        RecentsKindFilter.MANGA -> R.string.recents_kind_manga
        RecentsKindFilter.NOVEL -> R.string.recents_kind_novel
    }
