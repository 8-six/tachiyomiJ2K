package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsGroup
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsItem
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsSection
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.HopperHiding
import eu.kanade.tachiyomi.feature.library.state.HopperLongPress
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.core.ui.R as UiR

// J2K lists the unread badge choices from hidden to the full count.
private val UnreadModes = listOf(UnreadBadgeMode.NONE, UnreadBadgeMode.DOT, UnreadBadgeMode.COUNT)

/** The J2K `Badges` tab: the unread badge, then the language, source and download badges. */
@Composable
internal fun LibraryBadgesTab(
    state: LibraryDisplaySheetState,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onBadgesChange: (LibraryBadgeSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val badges = state.badges
    val display = state.display

    Column(modifier = modifier.fillMaxWidth()) {
        TachiSettingsSection(title = stringResource(R.string.library_badges_tab))

        TachiChoiceButtons(
            title = stringResource(R.string.library_badge_unread_title),
            options = UnreadModes.map { mode -> stringResource(mode.labelRes()) },
            selected = UnreadModes.indexOf(badges.unreadMode),
            onSelect = { index -> onBadgesChange(badges.copy(unreadMode = UnreadModes[index])) },
        )

        TachiSettingsGroup(
            items =
                listOf(
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_display_hide_start_reading),
                        isChecked = display.isStartReadingHidden,
                        onCheckedChange = { isOn -> onDisplayChange(display.copy(isStartReadingHidden = isOn)) },
                    ),
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_badge_language),
                        isChecked = badges.isLanguageBadgeShown,
                        onCheckedChange = { isOn -> onBadgesChange(badges.copy(isLanguageBadgeShown = isOn)) },
                    ),
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_badge_source),
                        isChecked = display.isSourceBadgeShown,
                        onCheckedChange = { isOn -> onDisplayChange(display.copy(isSourceBadgeShown = isOn)) },
                    ),
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_badge_download),
                        isChecked = badges.isDownloadBadgeShown,
                        onCheckedChange = { isOn -> onBadgesChange(badges.copy(isDownloadBadgeShown = isOn)) },
                    ),
                    TachiSettingsItem.Switch(
                        label = stringResource(R.string.library_badge_item_count),
                        isChecked = display.isCategoryItemCountShown,
                        onCheckedChange = { isOn -> onDisplayChange(display.copy(isCategoryItemCountShown = isOn)) },
                    ),
                ),
        )
    }
}

/**
 * The J2K `Categories` tab: where folded dynamic groups go, empty categories while filtering, when the
 * category selector hides and what a long press on it does.
 */
@Composable
internal fun LibraryCategoriesTab(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
    onEditCategories: (() -> Unit)? = {},
) {
    val hidings = HopperHiding.entries
    val longPresses = HopperLongPress.entries

    Column(modifier = modifier.fillMaxWidth()) {
        TachiSettingsSection(title = stringResource(R.string.library_categories))

        TachiSettingsGroup(
            items =
                categorySwitches(display = display, onDisplayChange = onDisplayChange) +
                    listOf(
                        TachiSettingsItem.Menu(
                            label = stringResource(R.string.library_categories_long_press),
                            options = longPresses.map { action -> stringResource(action.labelRes()) },
                            selected = longPresses.indexOf(display.hopperLongPress),
                            onSelect = { index -> onDisplayChange(display.copy(hopperLongPress = longPresses[index])) },
                        ),
                    ),
        )

        TachiChoiceButtons(
            title = stringResource(R.string.library_categories_hide_selector),
            options = hidings.map { hiding -> stringResource(hiding.labelRes()) },
            selected = hidings.indexOf(display.hopperHiding),
            onSelect = { index -> onDisplayChange(display.copy(hopperHiding = hidings[index])) },
        )

        // J2K leaves the button out where the sheet opens over the settings.
        onEditCategories?.let { open -> CategoryLinks(onEditCategories = open) }
    }
}

// J2K's order, with Tachi's two switches beside the ones they belong to.
@Composable
private fun categorySwitches(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
): List<TachiSettingsItem> =
    listOf(
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_show_current),
            isChecked = display.isCurrentCategoryShown,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCurrentCategoryShown = isOn)) },
            subtitle = stringResource(R.string.library_categories_show_current_summary),
            // As in J2K, there is nothing to name with one category on screen.
            isEnabled = display.isAllCategoriesShown,
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_show_all),
            isChecked = display.isAllCategoriesShown,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isAllCategoriesShown = isOn)) },
            subtitle = stringResource(R.string.library_categories_show_all_summary),
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_search_all),
            isChecked = display.isSearchAcrossCategories,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isSearchAcrossCategories = isOn)) },
            subtitle = stringResource(R.string.library_categories_search_all_summary),
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_dynamic_to_bottom),
            isChecked = display.isCollapsedDynamicAtBottom,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCollapsedDynamicAtBottom = isOn)) },
            subtitle = stringResource(R.string.library_categories_dynamic_to_bottom_summary),
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_empty_while_filtering),
            isChecked = display.isShowingEmptyCategoriesWhileFiltering,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isShowingEmptyCategoriesWhileFiltering = isOn)) },
        ),
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_categories_hide_update_button),
            isChecked = display.isCategoryUpdateButtonHidden,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCategoryUpdateButtonHidden = isOn)) },
        ),
    )

// The way out of the categories group: to the category editor.
@Composable
private fun CategoryLinks(onEditCategories: () -> Unit) {
    TachiTextButton(
        onClick = onEditCategories,
        modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin - scaled(12.dp)),
    ) {
        Icon(painter = painterResource(R.drawable.ic_label_outline_24dp), contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.library_add_edit_categories))
    }
}

private fun HopperHiding.labelRes(): Int =
    when (this) {
        HopperHiding.NEVER -> R.string.library_categories_hide_never
        HopperHiding.WHILE_SCROLLING -> R.string.library_categories_hide_while_scrolling
        HopperHiding.ALWAYS -> R.string.library_categories_hide_always
    }

private fun HopperLongPress.labelRes(): Int =
    when (this) {
        HopperLongPress.SEARCH -> UiR.string.ui_search
        HopperLongPress.EXPAND_COLLAPSE -> R.string.library_categories_long_press_expand
        HopperLongPress.DISPLAY_OPTIONS -> R.string.library_display_options
        HopperLongPress.GROUP_BY -> R.string.library_group_by
        HopperLongPress.RANDOM_SERIES -> R.string.library_categories_long_press_random
    }

private fun UnreadBadgeMode.labelRes(): Int =
    when (this) {
        UnreadBadgeMode.NONE -> R.string.library_badge_unread_hidden
        UnreadBadgeMode.DOT -> R.string.library_badge_unread_dot
        UnreadBadgeMode.COUNT -> R.string.library_badge_unread_count
    }
