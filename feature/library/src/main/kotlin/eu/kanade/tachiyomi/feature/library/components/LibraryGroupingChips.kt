package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R

private val ChipGap = 8.dp

// Ungrouped is only offered next to categories; without them the category grouping already reads as ungrouped.
internal fun libraryGroupingOptions(hasCategories: Boolean): List<LibraryGrouping> =
    GroupingOrder.filter { grouping -> grouping != LibraryGrouping.UNGROUPED || hasCategories }

private val GroupingOrder =
    listOf(
        LibraryGrouping.CATEGORY,
        LibraryGrouping.MEDIA_KIND,
        LibraryGrouping.TAG,
        LibraryGrouping.SOURCE,
        LibraryGrouping.STATUS,
        LibraryGrouping.AUTHOR,
        LibraryGrouping.TRACKING_STATUS,
        LibraryGrouping.LANGUAGE,
        LibraryGrouping.UNGROUPED,
    )

/** What the library is grouped by, as one row of chips. */
@Composable
internal fun LibraryGroupingChips(
    grouping: LibraryGrouping,
    hasCategories: Boolean,
    onGroupingChange: (LibraryGrouping) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = remember(hasCategories) { libraryGroupingOptions(hasCategories) }
    // Without categories the two groupings show the same single section.
    val shown = if (!hasCategories && grouping == LibraryGrouping.UNGROUPED) LibraryGrouping.CATEGORY else grouping
    val list = rememberLazyListState(initialFirstVisibleItemIndex = options.indexOf(shown).coerceAtLeast(0))

    LazyRow(
        state = list,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(scaled(ChipGap)),
    ) {
        items(options) { option ->
            TachiFilterChip(
                selected = option == shown,
                onClick = { onGroupingChange(option) },
                label = { Text(text = stringResource(option.labelRes(hasCategories))) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(option.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                border = null,
            )
        }
    }
}

private fun LibraryGrouping.labelRes(hasCategories: Boolean): Int =
    when (this) {
        LibraryGrouping.CATEGORY -> if (hasCategories) R.string.library_categories else R.string.library_group_by_none
        LibraryGrouping.MEDIA_KIND -> R.string.library_group_by_kind
        LibraryGrouping.TAG -> R.string.library_group_by_tag
        LibraryGrouping.SOURCE -> R.string.library_group_by_source
        LibraryGrouping.STATUS -> R.string.library_group_by_status
        LibraryGrouping.TRACKING_STATUS -> R.string.library_group_by_tracking
        LibraryGrouping.AUTHOR -> R.string.library_group_by_author
        LibraryGrouping.LANGUAGE -> R.string.library_group_by_language
        LibraryGrouping.UNGROUPED -> R.string.library_group_by_none
    }

private fun LibraryGrouping.iconRes(): Int =
    when (this) {
        LibraryGrouping.CATEGORY -> R.drawable.ic_label_outline_24dp
        LibraryGrouping.MEDIA_KIND -> R.drawable.ic_library_books_24dp
        LibraryGrouping.TAG -> R.drawable.ic_style_24dp
        LibraryGrouping.SOURCE -> R.drawable.ic_browse_24dp
        LibraryGrouping.STATUS -> R.drawable.ic_progress_clock_24dp
        LibraryGrouping.TRACKING_STATUS -> R.drawable.ic_sync_24dp
        LibraryGrouping.AUTHOR -> R.drawable.ic_author_24dp
        LibraryGrouping.LANGUAGE -> R.drawable.ic_translate_24dp
        LibraryGrouping.UNGROUPED -> R.drawable.ic_ungroup_24dp
    }
