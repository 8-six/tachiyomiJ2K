package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent

/** J2K's mark for a gap in the chapter numbers: a line with how many chapters are missing. */
@Composable
internal fun MissingChaptersDivider(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    horizontal = LocalTachiSpacing.current.scaled(16.dp),
                    vertical = LocalTachiSpacing.current.scaled(4.dp),
                ),
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(12.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TachiDivider(modifier = Modifier.weight(1f))
        Text(
            text = pluralStringResource(R.plurals.entry_missing_chapters_gap, count, count),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
        )
        TachiDivider(modifier = Modifier.weight(1f))
    }
}

// A tap opens the chapter, or toggles it while a selection is active.
internal fun EntryActions.onChapterTap(
    path: String,
    isSelecting: Boolean,
    visibleChapterPaths: List<String> = emptyList(),
) {
    if (isSelecting) {
        onSelectionEvent(EntrySelectionEvent.Toggled(path))
    } else {
        onChapterRowClick?.invoke(path, visibleChapterPaths) ?: onChapterClick(path)
    }
}
