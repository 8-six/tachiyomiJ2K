package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsGroup
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsItem
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryJump
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.withLayout

private val UnreadModes = listOf(UnreadBadgeMode.NONE, UnreadBadgeMode.DOT, UnreadBadgeMode.COUNT)

/** The format of the library and how its covers are cut. */
@Composable
internal fun LibraryDisplayPage(
    display: LibraryDisplaySettings,
    gridWidthPx: Int,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    PanelPage(modifier = modifier) {
        LibraryFormatPicker(
            selected = display.layout,
            onSelect = { layout -> onDisplayChange(display.withLayout(layout)) },
        )

        if (display.layout.isGrid) {
            LibraryColumnsSlider(
                gridSize = display.gridSize,
                gridWidthPx = gridWidthPx,
                onGridSizeChange = { size -> onDisplayChange(display.copy(gridSize = size)) },
                modifier = Modifier.padding(top = LocalTachiSpacing.current.small),
            )
        }

        TachiSettingsGroup(
            items = coverSwitches(display = display, onDisplayChange = onDisplayChange),
            modifier = Modifier.padding(top = LocalTachiSpacing.current.small),
        )
    }
}

@Composable
private fun PanelPage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = spacing.medium),
        content = content,
    )
}

// Rows and lists have covers of one shape, so only a grid asks about it.
@Composable
private fun coverSwitches(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
): List<TachiSettingsItem> {
    val outline =
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_cover_outline),
            isChecked = display.isOutlineOnCovers,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isOutlineOnCovers = isOn)) },
        )

    if (!display.layout.isGrid) return listOf(outline)

    return listOfNotNull(
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_uniform_covers),
            isChecked = display.isUniformGrid,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isUniformGrid = isOn)) },
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_staggered_grid),
            isChecked = display.isStaggeredGrid,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isStaggeredGrid = isOn)) },
            subtitle = stringResource(R.string.library_display_staggered_needs_non_uniform),
            isEnabled = !display.isUniformGrid,
        ),
        outline,
        if (display.layout == LibraryLayout.COMPACT_GRID) {
            TachiSettingsItem.Switch(
                label = stringResource(R.string.library_display_compact_authors),
                isChecked = display.isCompactGridAuthors,
                onCheckedChange = { isOn -> onDisplayChange(display.copy(isCompactGridAuthors = isOn)) },
            )
        } else {
            null
        },
    )
}

/** The badges of the covers, over three covers that wear them. */
@Composable
internal fun LibraryBadgesPage(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val badges = state.badgeSettings
    val display = state.display
    val changeBadges = { changed: LibraryBadgeSettings -> onEvent(LibraryEvent.BadgeSettingsChanged(changed)) }

    PanelPage(modifier = modifier) {
        LibraryBadgesPreview(badges = badges, isSourceShown = display.isSourceBadgeShown)
        TachiChoiceButtons(
            title = stringResource(R.string.library_filter_unread),
            options = UnreadModes.map { mode -> stringResource(mode.labelRes()) },
            selected = UnreadModes.indexOf(badges.unreadMode),
            onSelect = { index -> changeBadges(badges.copy(unreadMode = UnreadModes[index])) },
        )
        TachiSettingsGroup(
            items =
                listOf(
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_group_by_language),
                        isChecked = badges.isLanguageBadgeShown,
                        onCheckedChange = { isOn -> changeBadges(badges.copy(isLanguageBadgeShown = isOn)) },
                    ),
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_sort_source),
                        isChecked = display.isSourceBadgeShown,
                        onCheckedChange = { isOn -> onDisplayChange(display.copy(isSourceBadgeShown = isOn)) },
                    ),
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_downloads),
                        isChecked = badges.isDownloadBadgeShown,
                        onCheckedChange = { isOn -> changeBadges(badges.copy(isDownloadBadgeShown = isOn)) },
                    ),
                ),
        )
    }
}

/** The way to another category and which ones show, under the categories of the panel. */
@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // The list of the panel holds them.
@Composable
internal fun LibraryJumpSettings(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
) {
    TachiChoiceButtons(
        title = stringResource(R.string.library_jump),
        options = LibraryCategoryJump.entries.map { jump -> stringResource(jump.labelRes()) },
        selected = display.categoryJump.ordinal,
        onSelect = { index -> onDisplayChange(display.copy(categoryJump = LibraryCategoryJump.entries[index])) },
    )
    TachiSettingsGroup(
        items =
            listOf(
                TachiSettingsItem.Switch(
                    label = stringResource(R.string.library_categories_show_all),
                    isChecked = display.isAllCategoriesShown,
                    onCheckedChange = { isOn -> onDisplayChange(display.copy(isAllCategoriesShown = isOn)) },
                ),
                TachiSettingsItem.Switch(
                    label = stringResource(R.string.library_categories_folded_as_row),
                    isChecked = display.isCollapsedAsRow,
                    onCheckedChange = { isOn -> onDisplayChange(display.copy(isCollapsedAsRow = isOn)) },
                ),
            ),
    )
}

private fun UnreadBadgeMode.labelRes(): Int =
    when (this) {
        UnreadBadgeMode.NONE -> R.string.library_badge_unread_hidden
        UnreadBadgeMode.DOT -> R.string.library_badge_unread_dot
        UnreadBadgeMode.COUNT -> R.string.library_badge_unread_count
    }

private fun LibraryCategoryJump.labelRes(): Int =
    when (this) {
        LibraryCategoryJump.NONE -> R.string.library_jump_none
        LibraryCategoryJump.ROW -> R.string.library_format_row
        LibraryCategoryJump.BUTTON -> R.string.library_jump_button
    }
