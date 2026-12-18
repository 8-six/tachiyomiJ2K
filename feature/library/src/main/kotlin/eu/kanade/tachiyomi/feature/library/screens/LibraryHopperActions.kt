package eu.kanade.tachiyomi.feature.library.screens

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.components.filterSheetState
import eu.kanade.tachiyomi.feature.library.state.HopperLongPress
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

/** What a long press on the category selector does, as chosen in the display options. */
internal fun libraryHopperLongPress(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onSheetChange: (LibrarySheet) -> Unit,
    onSearch: () -> Unit,
    onEntryClick: (WorkKey) -> Unit,
): () -> Unit =
    {
        when (state.display.hopperLongPress) {
            HopperLongPress.SEARCH -> {
                onSearch()
            }

            HopperLongPress.EXPAND_COLLAPSE -> {
                // Every section open means the next press folds them, as the drawer's button does.
                state.filterSheetState().areAllExpanded?.let { areAllExpanded ->
                    onEvent(LibraryEvent.AllSectionsCollapsedChanged(isCollapsed = areAllExpanded))
                }
            }

            HopperLongPress.DISPLAY_OPTIONS -> {
                onSheetChange(LibrarySheet.DISPLAY)
            }

            HopperLongPress.GROUP_BY -> {
                onSheetChange(LibrarySheet.GROUPING)
            }

            HopperLongPress.RANDOM_SERIES -> {
                state.sections
                    .flatMap { section -> section.entries }
                    .randomOrNull()
                    ?.let { entry -> onEntryClick(entry.key) }
            }
        }
    }
