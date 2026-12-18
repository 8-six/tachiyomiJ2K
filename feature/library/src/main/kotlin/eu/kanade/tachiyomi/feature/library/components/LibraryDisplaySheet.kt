package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

const val LIBRARY_DISPLAY_SHEET_TAG = "library_display_sheet"

private val SheetBottom = 16.dp
private val SheetTopMargin = 72.dp

/** The settings the J2K display options sheet edits. */
@Immutable
internal data class LibraryDisplaySheetState(
    val display: LibraryDisplaySettings,
    val badges: LibraryBadgeSettings,
    val sections: List<LibrarySection> = emptyList(),
)

internal fun LibraryUiState.displaySheetState(): LibraryDisplaySheetState =
    LibraryDisplaySheetState(display = display, badges = badgeSettings, sections = sections)

/** The J2K `Display options`, as one sheet with a group each for the display, the badges and the categories. */
@Suppress("LongParameterList") // The three settings groups and their callbacks are separate inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryDisplaySheet(
    state: LibraryDisplaySheetState,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onBadgesChange: (LibraryBadgeSettings) -> Unit,
    onDismiss: () -> Unit,
    onEditCategories: () -> Unit = {},
    onGroupBy: () -> Unit = {},
) {
    // M3 leaves a 72 dp margin above an expanded modal sheet; the content scrolls inside what is left.
    val maxHeight =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        } - SheetTopMargin

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
            ),
    ) {
        LibraryDisplaySheetContent(
            state = state,
            onDisplayChange = onDisplayChange,
            onBadgesChange = onBadgesChange,
            modifier = Modifier.heightIn(max = maxHeight),
            onEditCategories = onEditCategories,
            onGroupBy = onGroupBy,
        )
    }
}

@Suppress("LongParameterList") // The three settings groups and their callbacks are separate inputs.
@Composable
internal fun LibraryDisplaySheetContent(
    state: LibraryDisplaySheetState,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onBadgesChange: (LibraryBadgeSettings) -> Unit,
    modifier: Modifier = Modifier,
    onEditCategories: () -> Unit = {},
    onGroupBy: () -> Unit = {},
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = SheetBottom)
                .testTag(LIBRARY_DISPLAY_SHEET_TAG),
    ) {
        LibraryDisplayTab(
            display = state.display,
            onDisplayChange = onDisplayChange,
            sections = state.sections,
        )
        LibraryBadgesTab(state = state, onDisplayChange = onDisplayChange, onBadgesChange = onBadgesChange)
        LibraryCategoriesTab(
            display = state.display,
            onDisplayChange = onDisplayChange,
            onEditCategories = onEditCategories,
            onGroupBy = onGroupBy,
        )
    }
}

@Preview
@Composable
private fun LibraryDisplaySheetPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryDisplaySheetContent(
            state = LibraryDisplaySheetState(display = LibraryDisplaySettings(), badges = LibraryBadgeSettings()),
            onDisplayChange = {},
            onBadgesChange = {},
        )
    }
}
