package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.components.LibraryCategoryHopper
import eu.kanade.tachiyomi.feature.library.components.LibraryCurrentCategoryCard
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibraryHopperActions
import eu.kanade.tachiyomi.feature.library.components.LibraryHopperSections
import eu.kanade.tachiyomi.feature.library.components.LibraryScroller
import eu.kanade.tachiyomi.feature.library.components.currentSectionPosition
import eu.kanade.tachiyomi.feature.library.components.headerIndexes
import eu.kanade.tachiyomi.feature.library.components.hopperExit
import eu.kanade.tachiyomi.feature.library.components.librarySectionHeaderTitle
import eu.kanade.tachiyomi.feature.library.components.librarySectionTitle
import eu.kanade.tachiyomi.feature.library.state.LibraryCategorySwitcher
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
private fun rememberHopperSections(
    model: LibraryGridModel,
    scroller: LibraryScroller,
    hasEntries: Boolean,
): LibraryHopperSections? {
    val headerIndexes = remember(model) { model.headerIndexes() }
    val sectionTitles = model.sections.map { section -> librarySectionHeaderTitle(section.key, section.title) }
    val currentSection by remember(headerIndexes, scroller) {
        derivedStateOf { currentSectionPosition(headerIndexes, scroller.firstVisibleItemIndex) }
    }

    return LibraryHopperSections(
        titles = sectionTitles,
        headerIndexes = headerIndexes,
        current = currentSection,
        counts =
            model.sections
                .map { section -> section.entries.size }
                .takeIf { model.display.isCategoryItemCountShown }
                .orEmpty(),
    ).takeIf { hasEntries && headerIndexes.size > 1 }
}

// One category on screen: the selector lists them all and the grid shows the picked one.
@Composable
private fun singleCategoryHopper(
    state: LibraryUiState,
    current: Int,
): LibraryHopperSections? =
    LibraryHopperSections(
        titles = state.sections.map { section -> librarySectionHeaderTitle(section.key, section.title) },
        headerIndexes = state.sections.indices.toList(),
        current = current,
        counts =
            state.sections
                .map { section -> section.entries.size }
                .takeIf { state.display.isCategoryItemCountShown }
                .orEmpty(),
    ).takeIf { state.hasEntries }

@Composable
private fun switcherHopper(
    state: LibraryUiState,
    switcher: LibraryCategorySwitcher,
): LibraryHopperSections? =
    LibraryHopperSections(
        titles =
            switcher.choices.map { choice ->
                choice.name ?: librarySectionTitle(key = LibraryGroupKey.Category(category = null), title = null)
            },
        headerIndexes = switcher.choices.indices.toList(),
        current = switcher.current,
        counts =
            switcher.choices
                .map { choice -> choice.count }
                .takeIf { state.display.isCategoryItemCountShown }
                .orEmpty(),
    ).takeIf { state.hasEntries }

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryHopperSlot(
    sections: LibraryHopperSections,
    scroller: LibraryScroller,
    scrollBehavior: FloatingToolbarScrollBehavior,
    onLongPress: () -> Unit,
    onSelectSingle: ((Int) -> Unit)?,
) {
    val scope = rememberCoroutineScope()
    val isBackwardScrollable by remember(scroller) { derivedStateOf { scroller.isBackwardScrollable } }
    val isForwardScrollable by remember(scroller) { derivedStateOf { scroller.isForwardScrollable } }

    // As in J2K the arrows follow what the list can still scroll, not the first and last category.
    val shown =
        if (onSelectSingle == null) {
            sections.copy(isPreviousEnabled = isBackwardScrollable, isNextEnabled = isForwardScrollable)
        } else {
            sections
        }

    LibraryCategoryHopper(
        sections = shown,
        actions =
            hopperActions(
                sections = sections,
                scroller = scroller,
                scope = scope,
                onSelectSingle = onSelectSingle,
                onLongPress = onLongPress,
            ),
        scrollBehavior = scrollBehavior,
    )
}

private fun hopperActions(
    sections: LibraryHopperSections,
    scroller: LibraryScroller,
    scope: CoroutineScope,
    onSelectSingle: ((Int) -> Unit)?,
    onLongPress: () -> Unit,
): LibraryHopperActions {
    val jump =
        libraryHopperJump(sections = sections, scroller = scroller, scope = scope, onSelectSingle = onSelectSingle)

    return LibraryHopperActions(
        onPrevious = {
            // Inside a category the up arrow first returns to that category's header.
            val header = sections.headerIndexes.getOrNull(sections.current) ?: 0
            val isInside = onSelectSingle == null && scroller.firstVisibleItemIndex > header

            jump(if (isInside) sections.current else sections.current - 1)
        },
        onNext = { jump(sections.current + 1) },
        onPreviousLongPress = { scope.launch { scroller.scrollTo(0) } },
        onNextLongPress = { scope.launch { scroller.scrollTo(scroller.lastIndex) } },
        onJump = jump,
        onCenterLongPress = onLongPress,
    )
}

// What the category selector and the grid share: the sections on screen and how a category is picked.
@Stable
internal data class LibraryHopperState(
    val model: LibraryGridModel,
    val sections: LibraryHopperSections?,
    val onSelectSingle: ((Int) -> Unit)?,
)

// With "show all categories" off the grid holds one category and the category selector swaps it.
@Composable
internal fun rememberLibraryHopperState(
    state: LibraryUiState,
    scroller: LibraryScroller,
    onCategorySelect: (Long) -> Unit = {},
): LibraryHopperState {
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
    val sections =
        when {
            switcher != null -> switcherHopper(state = state, switcher = switcher)
            isSingleCategory -> singleCategoryHopper(state = state, current = single)
            else -> rememberHopperSections(model = model, scroller = scroller, hasEntries = state.hasEntries)
        }

    val selectSingle =
        { position: Int ->
            singleIndex = position
            singleKey = state.sections.getOrNull(position)?.key
        }.takeIf { isSingleCategory }

    val selectCategory: (Int) -> Unit = { position ->
        switcher?.choices?.getOrNull(position)?.let { choice -> onCategorySelect(choice.id) }
    }

    return LibraryHopperState(
        model = model,
        sections = sections,
        onSelectSingle = if (switcher != null) selectCategory else selectSingle,
    )
}

/** The selector in the scaffold's button slot. It stays until it has left, since `hopper` is null at once. */
@Suppress("LongParameterList") // The selector, its visibility, the list it drives and the two callbacks.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibraryHopperFab(
    hopper: LibraryHopperSections?,
    isVisible: Boolean,
    scroller: LibraryScroller,
    scrollBehavior: FloatingToolbarScrollBehavior,
    onSelectSingle: ((Int) -> Unit)?,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastHopper by remember { mutableStateOf(hopper) }

    SideEffect { if (hopper != null) lastHopper = hopper }

    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = hopper != null && isVisible,
        modifier = modifier.imePadding().hopperExit(scrollBehavior),
        enter = scaleIn(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
    ) {
        lastHopper?.let { sections ->
            LibraryHopperSlot(
                sections = sections,
                scroller = scroller,
                scrollBehavior = scrollBehavior,
                onLongPress = onLongPress,
                onSelectSingle = onSelectSingle,
            )
        }
    }
}

/** Jumps to a category, as the selector and the empty search both do. */
internal fun libraryHopperJump(
    sections: LibraryHopperSections,
    scroller: LibraryScroller,
    scope: CoroutineScope,
    onSelectSingle: ((Int) -> Unit)?,
): (Int) -> Unit =
    { position ->
        if (onSelectSingle != null) {
            onSelectSingle(position)
            scope.launch { scroller.scrollTo(0) }
        } else {
            sections.headerIndexes.getOrNull(position)?.let { index -> scope.launch { scroller.scrollTo(index) } }
        }
    }

internal fun LibraryDisplaySettings.hopperPosition(): FabPosition =
    when (hopperGravity) {
        0 -> FabPosition.Start
        1 -> FabPosition.Center
        else -> FabPosition.End
    }

// The floating current category card, which jumps as the selector does.
@Composable
internal fun LibraryCategoryCardHost(
    sections: LibraryHopperSections,
    scroller: LibraryScroller,
    onSelectSingle: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val jump =
        libraryHopperJump(sections = sections, scroller = scroller, scope = scope, onSelectSingle = onSelectSingle)

    LibraryCurrentCategoryCard(sections = sections, onPick = jump, modifier = modifier)
}
