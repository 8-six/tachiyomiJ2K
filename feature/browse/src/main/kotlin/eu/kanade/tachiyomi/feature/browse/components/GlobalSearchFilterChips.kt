package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiVerticalDivider
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchEvent
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent

const val GLOBAL_SEARCH_PINNED_TAG = "global_search_pinned"
const val GLOBAL_SEARCH_CATEGORY_TAG = "global_search_category"
const val GLOBAL_SEARCH_EXTENSION_TAG = "global_search_extension"
const val GLOBAL_SEARCH_HAS_RESULTS_TAG = "global_search_has_results"

private val ChipSpacing = 8.dp
private val DividerHeight = 24.dp

/**
 * J2K's filter header: Pinned only and Has results, the source category, then Browse's All | Manga | Novel row when it
 * has a choice. A search limited to one extension shows only that extension, whose tap searches every source, and Has
 * results.
 */
@Composable
internal fun GlobalSearchFilterChips(
    state: GlobalSearchUiState,
    onEvent: (GlobalSearchEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .padding(bottom = scaled(ChipSpacing)),
        horizontalArrangement = Arrangement.spacedBy(scaled(ChipSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val extensionName = state.extensionName

        when {
            extensionName != null -> {
                TachiFilterChip(
                    label = stringResource(R.string.global_search_only_extension, extensionName),
                    selected = true,
                    onClick = { onEvent(GlobalSearchEvent.ExtensionFilterCleared) },
                    modifier = Modifier.testTag(GLOBAL_SEARCH_EXTENSION_TAG),
                )
            }

            // A category asks its own sources, whatever is pinned.
            state.category.active.isEmpty() -> {
                TachiFilterChip(
                    label = stringResource(R.string.global_search_pinned_only),
                    selected = state.isPinnedOnly,
                    onClick = { onEvent(GlobalSearchEvent.PinnedOnlyToggled) },
                    modifier = Modifier.testTag(GLOBAL_SEARCH_PINNED_TAG),
                )
            }

            else -> {}
        }

        TachiFilterChip(
            label = stringResource(R.string.global_search_has_results),
            selected = state.isOnlyWithResults,
            onClick = { onEvent(GlobalSearchEvent.OnlyWithResultsToggled) },
            modifier = Modifier.testTag(GLOBAL_SEARCH_HAS_RESULTS_TAG),
        )

        if (extensionName == null) {
            TachiFilterChip(
                label = state.category.active.ifEmpty { stringResource(R.string.source_categories) },
                selected = state.category.active.isNotEmpty(),
                onClick = { onEvent(GlobalSearchEvent.Category(SourceCategoryEvent.PickerOpened)) },
                modifier = Modifier.testTag(GLOBAL_SEARCH_CATEGORY_TAG),
            )
        }

        if (state.isShowingContentTypeFilter) {
            TachiVerticalDivider(modifier = Modifier.height(DividerHeight).padding(horizontal = scaled(4.dp)))

            SourceContentType.entries.forEach { type ->
                TachiFilterChip(
                    label = stringResource(type.labelRes()),
                    selected = type == state.contentType,
                    onClick = { onEvent(GlobalSearchEvent.ContentTypeSelected(type)) },
                )
            }
        }
    }
}
