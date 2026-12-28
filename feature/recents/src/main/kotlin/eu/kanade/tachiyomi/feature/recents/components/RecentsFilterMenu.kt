package eu.kanade.tachiyomi.feature.recents.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsShown
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val RECENTS_FILTER_SHOW_TAG = "recents_filter_show"
const val RECENTS_FILTER_KIND_TAG = "recents_filter_kind"

// Wide enough that the menu keeps its width from one page to the next.
private val MenuMinWidth = 248.dp

private enum class FilterPage {
    ROOT,
    SHOW,
    KIND,
}

/** What the list of Recents shows. The menu stays open, so the list is seen changing behind it. */
@Composable
internal fun RecentsFilterMenu(
    state: RecentsUiState,
    onEvent: (RecentsEvent) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(FilterPage.ROOT) }

    Box {
        RecentsFilterButton(
            active = if (state.isFiltered) "${state.shownSummary()}, ${state.kindSummary()}" else null,
            onClick = {
                page = FilterPage.ROOT
                isOpen = true
            },
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            TachiMenuPages(page = page, modifier = Modifier.widthIn(min = MenuMinWidth)) { shownPage ->
                when (shownPage) {
                    FilterPage.ROOT -> {
                        RootItems(state = state, onEvent = onEvent, onPage = { opened -> page = opened })
                    }

                    FilterPage.SHOW -> {
                        MenuTitle(title = R.string.recents_show, onBack = { page = FilterPage.ROOT })
                        RecentsShown.entries.forEach { shown ->
                            CheckItem(
                                label = shown.label(),
                                isChecked = shown in state.shown,
                                onClick = { onEvent(RecentsEvent.ShownToggled(shown)) },
                            )
                        }
                    }

                    FilterPage.KIND -> {
                        MenuTitle(title = R.string.recents_kind, onBack = { page = FilterPage.ROOT })
                        RecentsKindItems(
                            selected = state.kindFilter,
                            onPick = { kind -> onEvent(RecentsEvent.KindPicked(kind)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RootItems(
    state: RecentsUiState,
    onEvent: (RecentsEvent) -> Unit,
    onPage: (FilterPage) -> Unit,
) {
    Column {
        PageItem(
            title = R.string.recents_show,
            summary = state.shownSummary(),
            onClick = { onPage(FilterPage.SHOW) },
            modifier = Modifier.testTag(RECENTS_FILTER_SHOW_TAG),
        )

        if (state.hasNovels) {
            PageItem(
                title = R.string.recents_kind,
                summary = state.kindSummary(),
                onClick = { onPage(FilterPage.KIND) },
                modifier = Modifier.testTag(RECENTS_FILTER_KIND_TAG),
            )
        }

        CheckItem(
            label = R.string.recents_show_read_chapters,
            isChecked = state.isReadShown,
            onClick = { onEvent(RecentsEvent.ReadToggled) },
        )
    }
}

@Composable
private fun PageItem(
    @StringRes title: Int,
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiMenuItem(
        text = { Text(text = stringResource(title)) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        },
        onClick = onClick,
        modifier = modifier,
    )
}

// The first line of a submenu that took the menu's place: its title, which goes back.
@Composable
private fun MenuTitle(
    @StringRes title: Int,
    onBack: () -> Unit,
) {
    Column {
        TachiMenuItem(
            text = { Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.ui_back),
                )
            },
            onClick = onBack,
        )
        TachiDivider()
    }
}

@Composable
private fun CheckItem(
    @StringRes label: Int,
    isChecked: Boolean,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(text = stringResource(label)) },
        trailingIcon = { TachiCheckbox(checked = isChecked) },
        onClick = onClick,
        modifier =
            Modifier.semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(isChecked)
            },
    )
}

@Composable
@ReadOnlyComposable
private fun RecentsUiState.shownSummary(): String {
    val total = RecentsShown.entries.size

    return if (shown.size == total) {
        stringResource(R.string.recents_show_all)
    } else {
        shown.singleOrNull()?.let { only -> stringResource(only.label()) }
            ?: stringResource(R.string.recents_show_some, shown.size, total)
    }
}

@Composable
@ReadOnlyComposable
private fun RecentsUiState.kindSummary(): String = stringResource(kindFilter.label())

@StringRes
private fun RecentsShown.label(): Int =
    when (this) {
        RecentsShown.NEW_CHAPTERS -> R.string.recents_show_new_chapters
        RecentsShown.READ -> R.string.recents_show_read
        RecentsShown.UPCOMING -> R.string.recents_show_upcoming
        RecentsShown.ADDED -> R.string.recents_show_added
    }
