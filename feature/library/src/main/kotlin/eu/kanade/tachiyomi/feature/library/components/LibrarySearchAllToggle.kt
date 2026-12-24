package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.isOneCategoryShown

/** J2K's "show all categories" button in the search field. */
@Stable
internal data class LibrarySearchAllToggle(
    val isOn: Boolean,
    val onToggle: () -> Unit,
)

/** The button while a search would look in one category only, or was widened from it. */
internal fun LibraryUiState.searchAllToggle(onEvent: (LibraryEvent) -> Unit): LibrarySearchAllToggle? {
    val isOffered = isOneCategoryShown() && searchQuery.isNotBlank()
    val isOn = display.isSearchAcrossCategories

    return LibrarySearchAllToggle(isOn = isOn) {
        onEvent(LibraryEvent.DisplaySettingsChanged(display.copy(isSearchAcrossCategories = !isOn)))
    }.takeIf { isOffered }
}

@Composable
internal fun SearchAllButton(toggle: LibrarySearchAllToggle) {
    val icon =
        if (toggle.isOn) R.drawable.ic_unfold_less_horizontal_24dp else R.drawable.ic_unfold_more_horizontal_24dp
    val colors = MaterialTheme.colorScheme

    TachiTooltip(label = stringResource(R.string.library_categories_search_all)) {
        TachiIconToggleButton(checked = toggle.isOn, onCheckedChange = { toggle.onToggle() }) {
            Icon(
                imageVector = ImageVector.vectorResource(icon),
                contentDescription = stringResource(R.string.library_categories_search_all),
                tint = if (toggle.isOn) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}
