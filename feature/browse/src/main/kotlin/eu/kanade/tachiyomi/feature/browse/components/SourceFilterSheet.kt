package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceFilterPath
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_FILTER_SHEET_TAG = "source_filter_sheet"
const val SOURCE_FILTER_APPLY_TAG = "source_filter_apply"
const val SOURCE_FILTER_RESET_TAG = "source_filter_reset"
const val SOURCE_FILTER_SAVED_TAG = "source_filter_saved"
const val SOURCE_FILTER_SAVE_TAG = "source_filter_save"

private val FooterPadding = 8.dp

/**
 * J2K's SourceFilterSheet: the way to the saved searches when there are any, then the source's filters, with Reset,
 * Save search and Filter in a footer that stays put. Closing the sheet runs the filters when they changed, as J2K does.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourceFilterSheet(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiModalBottomSheet(
        onDismissRequest = { onEvent(SourceEvent.FiltersApplied) },
        modifier = modifier.testTag(SOURCE_FILTER_SHEET_TAG),
        // Open in full, so the footer shows at once as J2K's does.
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        TachiSheetHeader(title = stringResource(UiR.string.ui_filter), edge = TachiTokens.ListHorizontalMargin)

        LazyColumn(modifier = Modifier.weight(weight = 1f, fill = false)) {
            if (state.history.saved.isNotEmpty()) {
                item(key = SOURCE_FILTER_SAVED_TAG) {
                    SavedSearchesRow(onClick = { onEvent(SourceEvent.SavedSearchesOpened) })
                }
            }

            itemsIndexed(items = state.draftFilters.orEmpty()) { index, filter ->
                SourceFilterRow(filter = filter, path = SourceFilterPath(index = index), onEvent = onEvent)
            }
        }

        TachiDivider()
        FilterFooter(onEvent = onEvent)
    }
}

@Composable
private fun SavedSearchesRow(onClick: () -> Unit) {
    TachiListItem(
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick).testTag(SOURCE_FILTER_SAVED_TAG),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_bookmark_outline_24dp),
                contentDescription = null,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) {
        Text(text = stringResource(R.string.source_history_saved))
    }
}

@Composable
private fun FilterFooter(onEvent: (SourceEvent) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(scaled(FooterPadding)),
        horizontalArrangement = Arrangement.spacedBy(scaled(FooterPadding)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TachiTextButton(
            onClick = { onEvent(SourceEvent.FiltersReset) },
            modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(SOURCE_FILTER_RESET_TAG),
        ) {
            Text(text = stringResource(UiR.string.ui_reset))
        }

        Spacer(modifier = Modifier.weight(1f))

        TachiTooltip(label = stringResource(R.string.source_filter_save)) {
            TachiIconButton(
                onClick = { onEvent(SourceEvent.SaveSearchOpened) },
                modifier = Modifier.size(TachiTokens.TouchTarget).testTag(SOURCE_FILTER_SAVE_TAG),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_save_outline_24dp),
                    contentDescription = stringResource(R.string.source_filter_save),
                    modifier = Modifier.size(TachiTokens.Icon),
                )
            }
        }

        TachiFilledButton(
            onClick = { onEvent(SourceEvent.FiltersApplied) },
            modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(SOURCE_FILTER_APPLY_TAG),
        ) {
            Text(text = stringResource(UiR.string.ui_filter))
        }
    }
}
