package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

const val LIBRARY_DISPLAY_SHEET_TAG = "library_display_sheet"

private val SheetBottom = 16.dp

/** The settings the J2K display options sheet edits. */
@Immutable
internal data class LibraryDisplaySheetState(
    val display: LibraryDisplaySettings,
    val badges: LibraryBadgeSettings,
    val sections: List<LibrarySection> = emptyList(),
    /** The width of the grid behind the sheet; 0 when there is none, as over the settings. */
    val gridWidthPx: Int = 0,
)

internal fun LibraryUiState.displaySheetState(gridWidthPx: Int = 0): LibraryDisplaySheetState =
    LibraryDisplaySheetState(display = display, badges = badgeSettings, sections = sections, gridWidthPx = gridWidthPx)

/** The J2K `Display options`, with a group each for the display, the badges and the categories. */
@Suppress("LongParameterList") // The state, its two change callbacks, the categories action and the layout inputs.
@Composable
internal fun LibraryDisplaySheetContent(
    state: LibraryDisplaySheetState,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onBadgesChange: (LibraryBadgeSettings) -> Unit,
    modifier: Modifier = Modifier,
    onEditCategories: (() -> Unit)? = {},
    isScrollable: Boolean = true,
    onOpenSettings: (() -> Unit)? = null,
) {
    val scroll = rememberScrollState()

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (isScrollable) Modifier.verticalScroll(scroll) else Modifier)
                .padding(bottom = scaled(SheetBottom))
                .testTag(LIBRARY_DISPLAY_SHEET_TAG),
    ) {
        TachiSheetHeader(title = stringResource(R.string.library_display_options)) {
            onOpenSettings?.let { open ->
                TachiTooltip(label = stringResource(R.string.library_more_settings)) {
                    TachiIconButton(onClick = open) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.library_more_settings),
                        )
                    }
                }
            }
        }

        LibraryDisplayTab(
            display = state.display,
            onDisplayChange = onDisplayChange,
            sections = state.sections,
            gridWidthPx = state.gridWidthPx,
        )
        LibraryBadgesTab(state = state, onDisplayChange = onDisplayChange, onBadgesChange = onBadgesChange)
        LibraryCategoriesTab(
            display = state.display,
            onDisplayChange = onDisplayChange,
            onEditCategories = onEditCategories,
        )
    }
}

/** The J2K display options as a bottom sheet, like Sort by and Group by. */
@Suppress("LongParameterList") // The state, its change callbacks and the sheet's three actions.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryDisplaySheet(
    state: LibraryDisplaySheetState,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onBadgesChange: (LibraryBadgeSettings) -> Unit,
    onEditCategories: (() -> Unit)?,
    onDismiss: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
) {
    TachiModalBottomSheet(onDismissRequest = onDismiss) {
        LibraryDisplaySheetContent(
            state = state,
            onDisplayChange = onDisplayChange,
            onBadgesChange = onBadgesChange,
            onEditCategories = onEditCategories,
            onOpenSettings = onOpenSettings,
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
