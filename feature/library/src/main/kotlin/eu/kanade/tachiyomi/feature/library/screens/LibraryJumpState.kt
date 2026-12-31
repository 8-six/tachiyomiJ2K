package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibraryJumps
import eu.kanade.tachiyomi.feature.library.components.LibraryScroller
import eu.kanade.tachiyomi.feature.library.components.currentSectionPosition
import eu.kanade.tachiyomi.feature.library.components.headerIndexes
import eu.kanade.tachiyomi.feature.library.components.librarySectionHeaderTitle
import eu.kanade.tachiyomi.feature.library.components.librarySectionTitle
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryChoice
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What the ways to another category and the grid share: the categories of the page and how one is picked. */
@Stable
internal data class LibraryJumpState(
    val model: LibraryGridModel,
    /** Null while there is no other category to go to. */
    val jumps: LibraryJumps?,
    /** Set while one category shows at a time, where a pick swaps it. */
    val onSelectSingle: ((Int) -> Unit)?,
)

/** With "show all categories" off the grid holds one category, and a pick swaps it. */
@Composable
internal fun rememberLibraryJumpState(
    state: LibraryUiState,
    scroller: LibraryScroller,
    onCategorySelect: (Long) -> Unit = {},
): LibraryJumpState {
    val switcher = state.categorySwitcher
    val isSingleCategory =
        state.scope == null &&
            !state.display.isAllCategoriesShown &&
            !(state.searchQuery.isNotBlank() && state.display.isSearchAcrossCategories) &&
            state.sections.size > 1 &&
            state.isSectionHeaderShown()
    var singleIndex by rememberSaveable { mutableIntStateOf(0) }
    // The category stays picked by its key, so a search that drops empty categories does not move the pick.
    var singleKey by remember { mutableStateOf<LibraryGroupKey?>(null) }
    val keyed = state.sections.indexOfFirst { section -> section.key == singleKey }
    val single =
        keyed.takeIf { index -> index >= 0 }
            ?: singleIndex.coerceIn(minimumValue = 0, maximumValue = state.sections.lastIndex.coerceAtLeast(0))
    val model =
        rememberLibraryGridModel(
            state = state,
            shown = if (isSingleCategory) listOf(state.sections[single]) else state.sections,
        )
    val jumps =
        when {
            switcher != null -> {
                LibraryJumps(
                    titles = switcher.choices.map { choice -> choice.title() },
                    headerIndexes = switcher.choices.indices.toList(),
                    current = switcher.current,
                )
            }

            isSingleCategory -> {
                LibraryJumps(
                    titles = state.sections.map { section -> section.title() },
                    headerIndexes = state.sections.indices.toList(),
                    current = single,
                )
            }

            else -> {
                rememberListedJumps(model = model, scroller = scroller)
            }
        }

    val selectSingle =
        { position: Int ->
            singleIndex = position
            singleKey = state.sections.getOrNull(position)?.key
        }.takeIf { isSingleCategory }

    val selectCategory: (Int) -> Unit = { position ->
        switcher?.choices?.getOrNull(position)?.let { choice -> onCategorySelect(choice.id) }
    }

    return LibraryJumpState(
        model = model,
        jumps = jumps.takeIf { state.hasEntries && jumps.headerIndexes.size > 1 },
        onSelectSingle = if (switcher != null) selectCategory else selectSingle,
    )
}

@Composable
private fun rememberListedJumps(
    model: LibraryGridModel,
    scroller: LibraryScroller,
): LibraryJumps {
    val headerIndexes = remember(model) { model.headerIndexes() }
    val current by remember(headerIndexes, scroller) {
        derivedStateOf { currentSectionPosition(headerIndexes, scroller.firstVisibleItemIndex) }
    }

    return LibraryJumps(
        titles = model.sections.map { section -> section.title() },
        headerIndexes = headerIndexes,
        current = current,
    )
}

@Composable
private fun LibrarySection.title(): String = librarySectionHeaderTitle(key, title)

@Composable
private fun LibraryCategoryChoice.title(): String =
    name ?: librarySectionTitle(key = LibraryGroupKey.Category(category = null), title = null)

/** Goes to a category: scrolls the list to it, or brings it in where only one shows. */
internal fun LibraryJumpState.jump(
    scroller: LibraryScroller,
    scope: CoroutineScope,
): (Int) -> Unit =
    { position ->
        if (onSelectSingle != null) {
            onSelectSingle(position)
            scope.launch { scroller.scrollTo(0) }
        } else {
            jumps?.headerIndexes?.getOrNull(position)?.let { index -> scope.launch { scroller.scrollTo(index) } }
        }
    }

@Suppress("UnstableCollections") // The sections come from the screen state and change with it.
@Composable
internal fun rememberLibraryGridModel(
    state: LibraryUiState,
    shown: List<LibrarySection>,
): LibraryGridModel =
    remember(
        shown,
        state.display,
        state.coverRatios,
        state.grouping,
        state.isFilterActive,
        state.selectedKeys,
        state.runningUpdate,
        state.scope,
        state.categorySwitcher,
    ) {
        LibraryGridModel(
            sections = shown,
            display = state.display,
            coverRatios = state.coverRatios,
            isHeaderShown = state.isSectionHeaderShown(),
            isReorderable = state.grouping == LibraryGrouping.CATEGORY && !state.isFilterActive,
            selectedKeys = state.selectedKeys,
            isScoped = state.scope != null,
            runningUpdate = state.runningUpdate,
            switcher = state.categorySwitcher,
        )
    }
