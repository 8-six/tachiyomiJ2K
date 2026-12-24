package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.components.LibraryHopperSections
import eu.kanade.tachiyomi.feature.library.components.LibraryScroller
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.UNCATEGORIZED_CATEGORY_ID
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter

/** As in J2K, the list of every category opens on the one last seen, and [onReach] gets the one it stops on. */
@Composable
internal fun LastCategoryEffect(
    state: LibraryUiState,
    sections: LibraryHopperSections?,
    scroller: LibraryScroller,
    onReach: (Long?) -> Unit,
) {
    if (sections == null || !state.isEveryCategoryListed()) return

    var isPlaced by rememberSaveable { mutableStateOf(false) }

    val latestState by rememberUpdatedState(state)
    val latestSections by rememberUpdatedState(sections)
    val latestOnReach by rememberUpdatedState(onReach)

    // Before the list is first laid out, so it is never seen at its top.
    SideEffect {
        if (!isPlaced) {
            isPlaced = true

            val last = state.sections.indexOfFirst { section -> section.categoryId() == state.lastCategoryId() }

            if (last > 0 && !state.isLastUsedCategoryAtTop) scroller.startAt(sections.headerIndexes[last])
        }
    }

    LaunchedEffect(scroller) {
        snapshotFlow { scroller.isScrolling }
            .drop(1)
            .filter { isScrolling -> !isScrolling }
            .collect {
                val reached = latestState.sections.getOrNull(latestSections.current)?.categoryId()

                if (reached != latestState.lastCategoryId()) latestOnReach(reached)
            }
    }
}

private fun LibraryUiState.isEveryCategoryListed(): Boolean =
    !isLoading &&
        !isFilterActive &&
        display.isAllCategoriesShown &&
        grouping == LibraryGrouping.CATEGORY

private fun LibraryUiState.lastCategoryId(): Long? =
    selectedCategoryId?.takeUnless { id -> id == UNCATEGORIZED_CATEGORY_ID }

private fun LibrarySection.categoryId(): Long? = (key as? LibraryGroupKey.Category)?.category?.id
