package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip

const val LIBRARY_CATEGORY_CHIPS_TAG = "library_category_chips"

private val ChipGap = 8.dp

/** The categories in a row under the search; a tap goes to one, and the one on screen stays in view. */
@Composable
internal fun LibraryCategoryChips(
    jumps: LibraryJumps,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState()

    LaunchedEffect(jumps.current) { list.animateScrollToItem(jumps.current) }

    LazyRow(
        state = list,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = LocalTachiSpacing.current.small)
                .testTag(LIBRARY_CATEGORY_CHIPS_TAG),
        contentPadding = PaddingValues(horizontal = TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(scaled(ChipGap)),
    ) {
        itemsIndexed(jumps.titles) { index, title ->
            TachiFilterChip(
                label = title,
                selected = index == jumps.current,
                onClick = { onPick(index) },
                isQuiet = true,
            )
        }
    }
}
