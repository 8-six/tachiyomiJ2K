package eu.kanade.tachiyomi.feature.library.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.withLayout
import eu.kanade.tachiyomi.core.ui.R as UiR

const val LIBRARY_PANEL_TAG = "library_panel"

private val LabelBottom = 4.dp

/** The pages of the library's panel; all but the first go back to it. */
internal enum class LibraryPanelPage { MAIN, COVERS, BADGES, CATEGORIES }

/** What the library is grouped by and how it looks, all in one sheet. [gridWidthPx] is the grid's own width. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryPanel(
    state: LibraryUiState,
    gridWidthPx: Int,
    onEvent: (LibraryEvent) -> Unit,
    onDismiss: () -> Unit,
    /** Whether this screen can open the categories to edit them. */
    isEditOffered: Boolean = true,
) {
    val sheet =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    TachiModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        LibraryPanelContent(
            state = state,
            gridWidthPx = gridWidthPx,
            onEvent = onEvent,
            isEditOffered = isEditOffered,
        )
    }
}

@Suppress("LongParameterList") // The state, its events and where the panel opens.
@Composable
internal fun LibraryPanelContent(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
    gridWidthPx: Int = 0,
    initialPage: LibraryPanelPage = LibraryPanelPage.MAIN,
    isEditOffered: Boolean = true,
) {
    var page by rememberSaveable { mutableStateOf(initialPage) }
    val goBack = { page = LibraryPanelPage.MAIN }
    val changeDisplay = { display: LibraryDisplaySettings ->
        onEvent(LibraryEvent.DisplaySettingsChanged(display))
    }

    BackHandler(enabled = page != LibraryPanelPage.MAIN, onBack = goBack)

    TachiMenuPages(page = page, modifier = modifier.testTag(LIBRARY_PANEL_TAG)) { shown ->
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(bottom = LocalTachiSpacing.current.medium),
        ) {
            shown.title?.let { title -> PanelHeader(title = stringResource(title), onBack = goBack) }

            when (shown) {
                LibraryPanelPage.MAIN -> {
                    MainPage(
                        state = state,
                        gridWidthPx = gridWidthPx,
                        onEvent = onEvent,
                        onDisplayChange = changeDisplay,
                        onPageOpen = { opened -> page = opened },
                    )
                }

                LibraryPanelPage.COVERS -> {
                    LibraryCoversPage(display = state.display, onDisplayChange = changeDisplay)
                }

                LibraryPanelPage.BADGES -> {
                    LibraryBadgesPage(state = state, onEvent = onEvent, onDisplayChange = changeDisplay)
                }

                LibraryPanelPage.CATEGORIES -> {
                    LibraryCategoriesPage(
                        display = state.display,
                        onDisplayChange = changeDisplay,
                        onEdit = { onEvent(LibraryEvent.EditCategoriesClicked) }.takeIf { isEditOffered },
                    )
                }
            }
        }
    }
}

private val LibraryPanelPage.title: Int?
    get() =
        when (this) {
            LibraryPanelPage.MAIN -> null
            LibraryPanelPage.COVERS -> R.string.library_covers
            LibraryPanelPage.BADGES -> R.string.library_badges_tab
            LibraryPanelPage.CATEGORIES -> R.string.library_categories
        }

@Composable
private fun PanelHeader(
    title: String,
    onBack: () -> Unit,
) {
    TachiSheetHeader(
        title = title,
        edge = TachiTokens.ListHorizontalMargin,
        navigation = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
    )
}

/** The name of a group of the panel's choices. */
@Composable
internal fun PanelLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .padding(top = LocalTachiSpacing.current.medium, bottom = scaled(LabelBottom))
                .semantics { heading() },
    )
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // The column of the panel holds them.
@Composable
private fun MainPage(
    state: LibraryUiState,
    gridWidthPx: Int,
    onEvent: (LibraryEvent) -> Unit,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onPageOpen: (LibraryPanelPage) -> Unit,
) {
    val display = state.display

    PanelLabel(text = stringResource(R.string.library_group_by))
    LibraryGroupingChips(
        grouping = state.grouping,
        hasCategories = state.categories.size > 1,
        onGroupingChange = { grouping -> onEvent(LibraryEvent.GroupingChanged(grouping)) },
    )
    PanelLabel(text = stringResource(R.string.library_appearance))
    LibraryFormatPicker(
        selected = display.layout.format,
        onSelect = { format ->
            // The grid keeps the place it had for the titles.
            val layout = if (format == display.layout.format) display.layout else format.layout

            onDisplayChange(display.withLayout(layout))
        },
    )

    if (display.layout.isGrid) {
        LibraryColumnsSlider(
            gridSize = display.gridSize,
            gridWidthPx = gridWidthPx,
            onGridSizeChange = { size -> onDisplayChange(display.copy(gridSize = size)) },
        )
    }

    TachiCardGroups(modifier = Modifier.padding(top = LocalTachiSpacing.current.small)) {
        PageRow(
            title = R.string.library_covers,
            summary = R.string.library_covers_summary,
            icon = R.drawable.ic_grid_view_24dp,
            onClick = { onPageOpen(LibraryPanelPage.COVERS) },
        )
        PageRow(
            title = R.string.library_badges_tab,
            summary = R.string.library_badges_summary,
            icon = R.drawable.ic_new_releases_outline_24dp,
            onClick = { onPageOpen(LibraryPanelPage.BADGES) },
        )
        PageRow(
            title = R.string.library_categories,
            summary = R.string.library_categories_summary,
            icon = R.drawable.ic_label_outline_24dp,
            onClick = { onPageOpen(LibraryPanelPage.CATEGORIES) },
        )
    }
}

@Composable
private fun PageRow(
    @StringRes title: Int,
    @StringRes summary: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    TachiListItem(
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        leadingContent = { Icon(painter = painterResource(icon), contentDescription = null) },
        supportingContent = { Text(text = stringResource(summary)) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        colors = tachiItemColors(),
        textVerticalPadding = LocalTachiSpacing.current.itemVertical,
    ) {
        Text(text = stringResource(title))
    }
}

@Preview
@Composable
private fun LibraryPanelPreview() {
    TachiTheme(dynamicColor = false) { LibraryPanelContent(state = LibraryUiState(), onEvent = {}) }
}
