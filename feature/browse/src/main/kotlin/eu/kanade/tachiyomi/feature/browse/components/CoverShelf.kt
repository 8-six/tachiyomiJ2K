package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.feature.browse.state.SourceDisplay

// With the padding of the tile, which is also the gap between two covers.
private val TileWidth = 112.dp
private val AwaitedTitleGap = 4.dp
private const val AWAITED_COVERS = 6

/** The covers of a source side by side, with their titles below. A long title is cut, so every row has one height. */
@Suppress("UnstableCollections") // The covers come from the screen state and change with it.
@Composable
internal fun CoverShelf(
    entries: List<CatalogEntry>,
    modifier: Modifier = Modifier,
    tile: @Composable (entry: CatalogEntry, place: Modifier) -> Unit,
) {
    LazyRow(modifier = modifier.fillMaxWidth(), contentPadding = shelfPadding()) {
        items(items = entries, key = { entry -> entry.item.key.path }) { entry ->
            tile(entry, Modifier.width(TileWidth))
        }
    }
}

/** What a tile of a [CoverShelf] draws, the same for every shelf. */
internal val ShelfDisplay = SourceDisplay()
internal const val SHELF_TITLE_LINES = 1

/** The room of a [CoverShelf] that is still loading, so the page does not move when the covers come. */
@Composable
internal fun AwaitedCoverShelf(
    label: String,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        contentPadding = shelfPadding(),
        userScrollEnabled = false,
    ) {
        items(AWAITED_COVERS) {
            Column(modifier = Modifier.width(TileWidth).padding(scaled(TilePadding))) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(COVER_ASPECT)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = MaterialTheme.shapes.medium,
                            ),
                )
                Text(
                    text = "",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = scaled(AwaitedTitleGap)),
                )
            }
        }
    }
}

// The first cover stands where the cards of a list do.
@Composable
@ReadOnlyComposable
private fun shelfPadding(): PaddingValues = PaddingValues(horizontal = TachiTokens.CardMargin - scaled(TilePadding))
