package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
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

/** How the library looks: its format, what a grid asks about, the covers and their badges. */
@Composable
internal fun LibraryDisplayPage(
    state: LibraryUiState,
    gridWidthPx: Int,
    onEvent: (LibraryEvent) -> Unit,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val display = state.display
    val spacing = LocalTachiSpacing.current

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = spacing.medium),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        LibraryFormatPicker(
            selected = display.layout.format,
            onSelect = { format -> onDisplayChange(display.withLayout(format.layout(shared = display.layout))) },
        )

        if (display.layout.isGrid) {
            LibraryColumnsSlider(
                gridSize = display.gridSize,
                gridWidthPx = gridWidthPx,
                onGridSizeChange = { size -> onDisplayChange(display.copy(gridSize = size)) },
            )
        }

        Column {
            TachiGroupTitle(title = stringResource(R.string.library_covers))
            TachiSettingsGroup(items = coverSwitches(display = display, onDisplayChange = onDisplayChange))
        }

        LibraryBadgeChoices(state = state, onEvent = onEvent, onDisplayChange = onDisplayChange)
    }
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

    return listOf(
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
    ) + titleSwitches(display = display, onDisplayChange = onDisplayChange)
}

// The compact grid puts the title on the cover, with or without the author, or nowhere.
@Composable
private fun titleSwitches(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
): List<TachiSettingsItem> {
    if (display.layout.format != LibraryFormat.COMPACT) return emptyList()

    val hasTitles = display.layout == LibraryLayout.COMPACT_GRID

    return listOf(
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_titles),
            isChecked = hasTitles,
            onCheckedChange = { isOn ->
                val layout = if (isOn) LibraryLayout.COMPACT_GRID else LibraryLayout.COVER_ONLY_GRID

                onDisplayChange(display.copy(layout = layout))
            },
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_compact_authors),
            isChecked = display.isCompactGridAuthors,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCompactGridAuthors = isOn)) },
            isEnabled = hasTitles,
        ),
    )
}

// What the covers wear.
@Composable
private fun LibraryBadgeChoices(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val badges = state.badgeSettings
    val display = state.display
    val changeBadges = { changed: LibraryBadgeSettings -> onEvent(LibraryEvent.BadgeSettingsChanged(changed)) }

    Column(modifier = modifier) {
        TachiChoiceButtons(
            title = stringResource(R.string.library_filter_unread),
            options = UnreadModes.map { mode -> stringResource(mode.labelRes()) },
            selected = UnreadModes.indexOf(badges.unreadMode),
            onSelect = { index -> changeBadges(badges.copy(unreadMode = UnreadModes[index])) },
        )
        TachiGroupTitle(
            title = stringResource(R.string.library_badges),
            modifier = Modifier.padding(top = LocalTachiSpacing.current.small),
        )
        TachiSettingsGroup(
            items =
                listOf(
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_downloads),
                        isChecked = badges.isDownloadBadgeShown,
                        onCheckedChange = { isOn -> changeBadges(badges.copy(isDownloadBadgeShown = isOn)) },
                    ),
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
                ),
        )
    }
}

/**
 * The way to another category and which ones show, under the categories of the panel. [hasShowAll] is off where
 * every group shows anyway.
 */
@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // The list of the panel holds them.
@Composable
internal fun LibraryJumpSettings(
    display: LibraryDisplaySettings,
    hasShowAll: Boolean,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
) {
    TachiChoiceButtons(
        title = stringResource(R.string.library_jump),
        options = LibraryCategoryJump.entries.map { jump -> stringResource(jump.labelRes()) },
        selected = display.categoryJump.ordinal,
        onSelect = { index -> onDisplayChange(display.copy(categoryJump = LibraryCategoryJump.entries[index])) },
    )

    if (!hasShowAll) return

    TachiSettingsGroup(
        items =
            listOf(
                TachiSettingsItem.Switch(
                    label = stringResource(R.string.library_categories_show_all),
                    isChecked = display.isAllCategoriesShown,
                    onCheckedChange = { isOn -> onDisplayChange(display.copy(isAllCategoriesShown = isOn)) },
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
        LibraryCategoryJump.ROW -> R.string.library_jump_chips
        LibraryCategoryJump.BUTTON -> R.string.library_jump_button
    }
