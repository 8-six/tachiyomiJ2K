package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.feature.library.components.LibraryDisplaySheet
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheet
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheetActions
import eu.kanade.tachiyomi.feature.library.components.LibraryGroupingSheet
import eu.kanade.tachiyomi.feature.library.components.displaySheetState
import eu.kanade.tachiyomi.feature.library.components.filterSheetState
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

@Composable
internal fun LibrarySheetHost(
    sheet: LibrarySheet,
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onSheetChange: (LibrarySheet) -> Unit,
) {
    when (sheet) {
        LibrarySheet.NONE -> {
            // No sheet is open.
        }

        LibrarySheet.FILTER -> {
            LibraryFilterSheet(
                state = state.filterSheetState(),
                onFilterChange = { filter -> onEvent(LibraryEvent.FilterChanged(filter)) },
                // One sheet at a time: the other sheets take the filter sheet's place.
                actions =
                    LibraryFilterSheetActions(
                        onExpandAll = { expand ->
                            onEvent(LibraryEvent.AllSectionsCollapsedChanged(isCollapsed = !expand))
                        },
                        onGroupByClick = { onSheetChange(LibrarySheet.GROUPING) },
                        onDisplayOptionsClick = { onSheetChange(LibrarySheet.DISPLAY) },
                    ),
                onDismiss = { onSheetChange(LibrarySheet.NONE) },
            )
        }

        LibrarySheet.DISPLAY -> {
            LibraryDisplaySheet(
                state = state.displaySheetState(),
                onDisplayChange = { display -> onEvent(LibraryEvent.DisplaySettingsChanged(display)) },
                onBadgesChange = { badges -> onEvent(LibraryEvent.BadgeSettingsChanged(badges)) },
                onDismiss = { onSheetChange(LibrarySheet.NONE) },
                onEditCategories = {
                    onSheetChange(LibrarySheet.NONE)
                    onEvent(LibraryEvent.EditCategoriesClicked)
                },
            )
        }

        LibrarySheet.GROUPING -> {
            LibraryGroupingSheet(
                grouping = state.grouping,
                hasCategories = state.currentCategories.size > 1,
                onGroupingChange = { grouping -> onEvent(LibraryEvent.GroupingChanged(grouping)) },
                onDismiss = { onSheetChange(LibrarySheet.NONE) },
            )
        }
    }
}

/** The library sheet on screen; J2K shows one at a time. */
internal enum class LibrarySheet { NONE, FILTER, GROUPING, DISPLAY }
