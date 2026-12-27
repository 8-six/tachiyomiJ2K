package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.sortedBy

const val COVER_GALLERY_TAG = "cover_gallery"

private val MinCellWidth = 104.dp

/** J2K's second page of the edit sheet: every tracker's covers in a grid, a section per tracker. */
@Composable
internal fun EditCoverGallery(
    state: WorkEditState,
    sheet: EditSheetState,
    onEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lookup = state.lookup
    val sections =
        remember(lookup, sheet.sort) {
            lookup
                ?.covers
                .orEmpty()
                .sortedBy(sheet.sort, lookup?.coverLanguages.orEmpty())
                .groupBy { cover -> cover.service }
        }

    BackHandler(onBack = sheet::close)

    Column(modifier = modifier.testTag(COVER_GALLERY_TAG)) {
        GalleryTopBar(sheet = sheet, onBack = sheet::close)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(MinCellWidth),
            contentPadding =
                PaddingValues(
                    start = scaled(16.dp),
                    top = scaled(8.dp),
                    end = scaled(16.dp),
                    bottom = scaled(8.dp) + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
            horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
            verticalArrangement = Arrangement.spacedBy(scaled(8.dp)),
        ) {
            sections.forEach { (service, covers) ->
                item(key = "header:$service", span = { GridItemSpan(maxLineSpan) }) {
                    TachiHeadingText(text = service)
                }

                items(items = covers, key = { cover -> cover.url }) { cover ->
                    OfferedCoverCell(
                        state = state,
                        cover = cover,
                        onEvent = onEvent,
                        modifier = Modifier.fillMaxWidth(),
                        onPick = sheet::close,
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryTopBar(
    sheet: EditSheetState,
    onBack: () -> Unit,
) {
    TachiSheetHeader(
        title = stringResource(R.string.entry_edit_cover_gallery),
        edge = TachiTokens.ListHorizontalMargin,
        navigation = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.entry_menu_back),
                onClick = onBack,
            )
        },
    ) {
        SortButton(sort = sheet.sort, onSort = { sheet.sort = it })
    }
}
