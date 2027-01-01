package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.feature.library.R

const val LIBRARY_FILTER_ROW_TAG = "library_filter_row"
const val LIBRARY_FILTER_MENU_TAG = "library_filter_menu"

private val ChipGap = 8.dp

/** The filters in a row under the search, a chip for each, which opens its options. */
@Composable
internal fun LibraryFilterRow(
    isVisible: Boolean,
    choices: LibraryFilterChoices,
    onFilterChange: (LibraryFilter) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(visible = isVisible, modifier = modifier, enter = tachiUnfoldEnter(), exit = tachiFoldExit()) {
        // Not lazy: a lazy row would hold its first chip in place and let the clear button in off the screen.
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = LocalTachiSpacing.current.small)
                    .testTag(LIBRARY_FILTER_ROW_TAG)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = TachiTokens.ListHorizontalMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = choices.filter.isActive,
                enter = expandHorizontally(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                exit = shrinkHorizontally(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                TachiIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.library_clear_filters),
                    onClick = onReset,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(scaled(ChipGap))) {
                libraryFilterMenus(choices).forEach { menu ->
                    FilterMenuChip(menu = menu, onFilterChange = onFilterChange)
                }
            }
        }
    }
}

@Composable
private fun FilterMenuChip(
    menu: LibraryFilterMenu,
    onFilterChange: (LibraryFilter) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val picked = menu.picked
    val pick = { filter: LibraryFilter ->
        isOpen = false
        onFilterChange(filter)
    }

    Box {
        TachiFilterChip(
            selected = picked != null,
            onClick = { isOpen = true },
            label = { Text(text = picked?.label ?: menu.title, maxLines = 1) },
            // The chip then shows only the option.
            modifier = if (picked == null) Modifier else Modifier.semantics { stateDescription = menu.title },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
        )
        TachiDropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            modifier = Modifier.testTag(LIBRARY_FILTER_MENU_TAG),
        ) {
            FilterOption(
                label = stringResource(R.string.library_filter_any),
                isPicked = picked == null,
                onClick = { pick(menu.cleared) },
            )
            menu.options.forEach { option ->
                FilterOption(label = option.label, isPicked = option.isPicked, onClick = { pick(option.filter) })
            }
        }
    }
}

@Composable
private fun FilterOption(
    label: String,
    isPicked: Boolean,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(text = label) },
        isSelected = isPicked,
        trailingIcon =
            if (isPicked) {
                { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
            } else {
                null
            },
        onClick = onClick,
    )
}
