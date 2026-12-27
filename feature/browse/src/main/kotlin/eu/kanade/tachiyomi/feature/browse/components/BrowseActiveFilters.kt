package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent

private val ChipSpacing = 8.dp
private val TopGap = 4.dp

/** What the ⋮ limits the sources to, since the list alone does not say so. A press on a chip lifts its limit. */
@Composable
internal fun BrowseActiveFilters(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTypeActive = state.isShowingContentTypeFilter && state.contentType != SourceContentType.ALL
    val category = state.category.active

    if (!isTypeActive && category.isEmpty()) return

    Row(
        modifier =
            modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TachiTokens.CardMargin)
                .padding(top = scaled(TopGap)),
        horizontalArrangement = Arrangement.spacedBy(scaled(ChipSpacing)),
    ) {
        if (isTypeActive) {
            TachiFilterChip(
                label = stringResource(state.contentType.labelRes()),
                selected = true,
                onClick = { onEvent(BrowseEvent.ContentTypeSelected(SourceContentType.ALL)) },
            )
        }

        if (category.isNotEmpty()) {
            TachiFilterChip(
                label = category,
                selected = true,
                onClick = { onEvent(BrowseEvent.Category(SourceCategoryEvent.Picked(name = ""))) },
            )
        }
    }
}

internal fun SourceContentType.labelRes(): Int =
    when (this) {
        SourceContentType.ALL -> R.string.browse_kind_all
        SourceContentType.MANGA -> R.string.browse_kind_manga
        SourceContentType.NOVEL -> R.string.browse_kind_novel
    }
