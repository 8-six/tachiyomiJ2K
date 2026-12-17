package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings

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
        Column(modifier = Modifier.selectableGroup()) {
            UnreadModes.forEach { mode ->
                LibrarySheetRadioRow(
                    label = stringResource(mode.labelRes()),
                    isSelected = badges.unreadMode == mode,
                    onClick = { onBadgesChange(badges.copy(unreadMode = mode)) },
                )
            }
        }

        LibrarySheetSwitchRow(
            label = stringResource(R.string.library_badge_language),
            isChecked = badges.isLanguageBadgeShown,
            onCheckedChange = { isOn -> onBadgesChange(badges.copy(isLanguageBadgeShown = isOn)) },
        )
        LibrarySheetSwitchRow(
            label = stringResource(R.string.library_badge_source),
            isChecked = display.isSourceBadgeShown,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isSourceBadgeShown = isOn)) },
        )
        LibrarySheetSwitchRow(
            label = stringResource(R.string.library_badge_download),
            isChecked = badges.isDownloadBadgeShown,
            onCheckedChange = { isOn -> onBadgesChange(badges.copy(isDownloadBadgeShown = isOn)) },
        )
        LibrarySheetSwitchRow(
            label = stringResource(R.string.library_badge_item_count),
            isChecked = display.isCategoryItemCountShown,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCategoryItemCountShown = isOn)) },
        )
    }
}

/** The J2K `Categories` tab: where folded dynamic groups go, and empty categories while filtering. */
@Composable
internal fun LibraryCategoriesTab(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
    onEditCategories: () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        LibrarySheetSwitchRow(
            label = stringResource(R.string.library_categories_dynamic_to_bottom),
            isChecked = display.isCollapsedDynamicAtBottom,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCollapsedDynamicAtBottom = isOn)) },
            subtitle = stringResource(R.string.library_categories_dynamic_to_bottom_summary),
        )
        LibrarySheetSwitchRow(
            label = stringResource(R.string.library_categories_empty_while_filtering),
            isChecked = display.isShowingEmptyCategoriesWhileFiltering,
            onCheckedChange = { isOn ->
                onDisplayChange(display.copy(isShowingEmptyCategoriesWhileFiltering = isOn))
            },
        )
        TextButton(
            onClick = onEditCategories,
            modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin - 12.dp),
        ) {
            Icon(painter = painterResource(R.drawable.ic_label_outline_24dp), contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.library_add_edit_categories))
        }
    }
}

private fun UnreadBadgeMode.labelRes(): Int =
    when (this) {
        UnreadBadgeMode.NONE -> R.string.library_badge_unread_hidden
        UnreadBadgeMode.DOT -> R.string.library_badge_unread_dot
        UnreadBadgeMode.COUNT -> R.string.library_badge_unread_count
    }
