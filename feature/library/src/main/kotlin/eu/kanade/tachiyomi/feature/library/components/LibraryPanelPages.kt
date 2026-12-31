package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsGroup
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsItem
import eu.kanade.tachiyomi.core.ui.components.TachiValueRow
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryJump
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

private val TitlePlaces =
    listOf(LibraryLayout.COMFORTABLE_GRID, LibraryLayout.COMPACT_GRID, LibraryLayout.COVER_ONLY_GRID)

private val UnreadModes = listOf(UnreadBadgeMode.NONE, UnreadBadgeMode.DOT, UnreadBadgeMode.COUNT)

/** Where a grid puts the titles, and how the covers are cut. */
@Composable
internal fun LibraryCoversPage(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
) {
    if (display.layout.isGrid) {
        TachiChoiceButtons(
            title = stringResource(R.string.library_sort_title),
            options = TitlePlaces.map { layout -> stringResource(layout.titlePlace()) },
            selected = TitlePlaces.indexOf(display.layout),
            onSelect = { index -> onDisplayChange(display.copy(layout = TitlePlaces[index])) },
        )
    }

    TachiSettingsGroup(items = coverSwitches(display = display, onDisplayChange = onDisplayChange))
}

@Composable
private fun coverSwitches(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
): List<TachiSettingsItem> =
    listOfNotNull(
        if (display.layout == LibraryLayout.COMPACT_GRID) {
            TachiSettingsItem.Switch(
                label = stringResource(R.string.library_display_compact_authors),
                isChecked = display.isCompactGridAuthors,
                onCheckedChange = { isOn -> onDisplayChange(display.copy(isCompactGridAuthors = isOn)) },
            )
        } else {
            null
        },
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_cover_outline),
            isChecked = display.isOutlineOnCovers,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isOutlineOnCovers = isOn)) },
        ),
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
    )

@Composable
internal fun LibraryBadgesPage(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
) {
    val badges = state.badgeSettings
    val display = state.display
    val changeBadges = { changed: LibraryBadgeSettings -> onEvent(LibraryEvent.BadgeSettingsChanged(changed)) }

    TachiChoiceButtons(
        title = stringResource(R.string.library_badge_unread_title),
        options = UnreadModes.map { mode -> stringResource(mode.labelRes()) },
        selected = UnreadModes.indexOf(badges.unreadMode),
        onSelect = { index -> changeBadges(badges.copy(unreadMode = UnreadModes[index])) },
    )
    TachiSettingsGroup(
        items =
            listOf(
                TachiSettingsItem.Switch(
                    label = stringResource(R.string.library_badge_language),
                    isChecked = badges.isLanguageBadgeShown,
                    onCheckedChange = { isOn -> changeBadges(badges.copy(isLanguageBadgeShown = isOn)) },
                ),
                TachiSettingsItem.Switch(
                    label = stringResource(R.string.library_badge_source),
                    isChecked = display.isSourceBadgeShown,
                    onCheckedChange = { isOn -> onDisplayChange(display.copy(isSourceBadgeShown = isOn)) },
                ),
                TachiSettingsItem.Switch(
                    label = stringResource(R.string.library_badge_download),
                    isChecked = badges.isDownloadBadgeShown,
                    onCheckedChange = { isOn -> changeBadges(badges.copy(isDownloadBadgeShown = isOn)) },
                ),
            ),
    )
}

/** The way to another category, which ones show, and the way to edit them. */
@Composable
internal fun LibraryCategoriesPage(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onEdit: (() -> Unit)?,
) {
    PanelLabel(text = stringResource(R.string.library_jump))
    LibraryPreviewPicker(
        options =
            LibraryCategoryJump.entries.map { jump ->
                PreviewOption(label = stringResource(jump.labelRes())) { JumpPreview(jump) }
            },
        selected = display.categoryJump.ordinal,
        onSelect = { index -> onDisplayChange(display.copy(categoryJump = LibraryCategoryJump.entries[index])) },
    )
    TachiSettingsGroup(
        items = categorySwitches(display = display, onDisplayChange = onDisplayChange),
        modifier = Modifier.padding(vertical = LocalTachiSpacing.current.small),
    )

    if (onEdit == null) return

    TachiCardGroups {
        TachiValueRow(
            label = stringResource(R.string.library_edit_categories),
            value = null,
            onClick = onEdit,
            role = Role.Button,
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        )
    }
}

@Composable
private fun categorySwitches(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
): List<TachiSettingsItem> =
    listOf(
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_show_all),
            isChecked = display.isAllCategoriesShown,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isAllCategoriesShown = isOn)) },
            subtitle = stringResource(R.string.library_categories_show_all_summary),
        ),
        // With every category on the page a search already looks in all of them.
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_search_all),
            isChecked = display.isAllCategoriesShown || display.isSearchAcrossCategories,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isSearchAcrossCategories = isOn)) },
            isEnabled = !display.isAllCategoriesShown,
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_empty_while_filtering),
            isChecked = display.isShowingEmptyCategoriesWhileFiltering,
            onCheckedChange = { isOn ->
                onDisplayChange(display.copy(isShowingEmptyCategoriesWhileFiltering = isOn))
            },
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_folded_as_row),
            isChecked = display.isCollapsedAsRow,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCollapsedAsRow = isOn)) },
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_dynamic_to_bottom),
            isChecked = display.isCollapsedDynamicAtBottom,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCollapsedDynamicAtBottom = isOn)) },
            subtitle = stringResource(R.string.library_categories_dynamic_to_bottom_summary),
        ),
    )

private fun LibraryLayout.titlePlace(): Int =
    when (this) {
        LibraryLayout.COMPACT_GRID -> R.string.library_title_over

        LibraryLayout.COVER_ONLY_GRID -> R.string.library_title_none

        LibraryLayout.COMFORTABLE_GRID, LibraryLayout.LIST, LibraryLayout.ROW,
        -> R.string.library_title_under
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
