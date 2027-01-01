package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

/** With "show all categories" off the grid holds one category, and a pick swaps it. Groups of another kind all show. */
@Composable
internal fun rememberLibraryJumpState(
    state: LibraryUiState,
    scroller: LibraryScroller,
    onCategorySelect: (Long) -> Unit = {},
): LibraryJumpState {
    val switcher = state.categorySwitcher
    val model = rememberLibraryGridModel(state)
    val jumps =
        if (switcher != null) {
            LibraryJumps(
                titles = switcher.choices.map { choice -> choice.title() },
                headerIndexes = switcher.choices.indices.toList(),
                current = switcher.current,
            )
        } else {
            rememberListedJumps(model = model, scroller = scroller)
        }

    val selectCategory: (Int) -> Unit = { position ->
        switcher?.choices?.getOrNull(position)?.let { choice -> onCategorySelect(choice.id) }
    }

    return LibraryJumpState(
        model = model,
        jumps = jumps.takeIf { state.hasEntries && jumps.headerIndexes.size > 1 },
        onSelectSingle = selectCategory.takeIf { switcher != null },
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

@Composable
internal fun rememberLibraryGridModel(state: LibraryUiState): LibraryGridModel =
    remember(
        state.sections,
        state.display,
        state.coverRatios,
        state.grouping,
        state.isFilterActive,
        state.selectedKeys,
        state.scope,
        state.categorySwitcher,
    ) {
        LibraryGridModel(
            sections = state.sections,
            display = state.display,
            coverRatios = state.coverRatios,
            isReorderable = state.grouping == LibraryGrouping.CATEGORY && !state.isFilterActive,
            selectedKeys = state.selectedKeys,
            isScoped = state.scope != null,
            switcher = state.categorySwitcher,
        )
    }
