package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchEvent
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchUiState

const val GLOBAL_SEARCH_PINNED_TAG = "global_search_pinned"
const val GLOBAL_SEARCH_HAS_RESULTS_TAG = "global_search_has_results"

private val ChipSpacing = 8.dp
private val DividerHeight = 24.dp

/** J2K's filter header: Pinned only and Has results, then Browse's All | Manga | Novel row when it has a choice. */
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
                .padding(bottom = ChipSpacing),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TachiFilterChip(
            label = stringResource(R.string.global_search_pinned_only),
            selected = state.isPinnedOnly,
            onClick = { onEvent(GlobalSearchEvent.PinnedOnlyToggled) },
            modifier = Modifier.testTag(GLOBAL_SEARCH_PINNED_TAG),
        )
        TachiFilterChip(
            label = stringResource(R.string.global_search_has_results),
            selected = state.isOnlyWithResults,
            onClick = { onEvent(GlobalSearchEvent.OnlyWithResultsToggled) },
            modifier = Modifier.testTag(GLOBAL_SEARCH_HAS_RESULTS_TAG),
        )

        if (state.isShowingContentTypeFilter) {
            VerticalDivider(modifier = Modifier.height(DividerHeight).padding(horizontal = 4.dp))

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
