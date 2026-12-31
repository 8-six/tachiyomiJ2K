package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterFilter
import eu.kanade.tachiyomi.feature.manga.state.EntryListSettings
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

const val ENTRY_FILTER_BUTTON_TAG = "entry_filter_button"
const val ENTRY_FILTER_BADGE_TAG = "entry_filter_badge"

// Wide enough that the menu keeps its width from one page to the next.
private val MenuMinWidth = 248.dp

private enum class FilterPage(
    val title: Int,
) {
    ROOT(R.string.entry_filter_and_sort),
    LIST(R.string.entry_filter_list),
    SCANLATORS(R.string.entry_scanlators),
    DEFAULTS(R.string.entry_filter_defaults),
}

/** J2K's chapter sort and filter sheet as a menu on the filter button, so the list changes in view behind it. */
@Composable
internal fun EntryFilterButton(
    state: EntryUiState,
    suggestions: EntrySuggestions,
    actions: EntryActions,
    /** Opens the dialog with the order of the scanlators. */
    onScanlators: () -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(FilterPage.ROOT) }

    Box {
        FilterIcon(
            summary = activeFilters(state),
            onClick = {
                page = FilterPage.ROOT
                isOpen = true
            },
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            FilterMenuContent(
                state = state,
                suggestions = suggestions,
                actions = actions,
                page = page,
                onPage = { page = it },
                onPick = { action ->
                    isOpen = false
                    action()
                },
                onScanlators = onScanlators,
            )
        }
    }
}

@Composable
private fun FilterIcon(
    summary: String?,
    onClick: () -> Unit,
) {
    TachiTooltip(label = stringResource(R.string.entry_filter_and_sort)) {
        TachiIconButton(
            onClick = onClick,
            modifier =
                Modifier
                    .testTag(ENTRY_FILTER_BUTTON_TAG)
                    .semantics { if (summary != null) stateDescription = summary },
        ) {
            BadgedBox(
                badge = {
                    if (summary != null) {
                        Badge(
                            modifier = Modifier.testTag(ENTRY_FILTER_BADGE_TAG),
                            containerColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_filter_list_24dp),
                    contentDescription = stringResource(R.string.entry_filter_and_sort),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Suppress("LongParameterList") // The page's state, its inputs and the ways out of it.
@Composable
private fun FilterMenuContent(
    state: EntryUiState,
    suggestions: EntrySuggestions,
    actions: EntryActions,
    page: FilterPage,
    onPage: (FilterPage) -> Unit,
    /** Closes the menu and runs the action. */
    onPick: (() -> Unit) -> Unit,
    onScanlators: () -> Unit,
) {
    TachiMenuPages(page = page, modifier = Modifier.widthIn(min = MenuMinWidth)) { shownPage ->
        if (shownPage !=
            FilterPage.ROOT
        ) {
            TachiMenuTitle(title = stringResource(shownPage.title), onBack = { onPage(FilterPage.ROOT) })
        }

        when (shownPage) {
            FilterPage.ROOT -> {
                SortItems(settings = state.listSettings, onEvent = actions.onListEvent)
                TachiDivider()
                FilterItems(settings = state.listSettings, onEvent = actions.onListEvent)
                TachiDivider()
                PageItem(page = FilterPage.LIST, onPage = onPage)

                if (state.scanlators.order.size > 1) PageItem(page = FilterPage.SCANLATORS, onPage = onPage)
                if (state.listSettings.isLocal) PageItem(page = FilterPage.DEFAULTS, onPage = onPage)
            }

            FilterPage.LIST -> {
                ListItems(settings = state.listSettings, suggestions = suggestions, actions = actions)
            }

            FilterPage.SCANLATORS -> {
                ScanlatorItems(
                    scanlators = state.scanlators,
                    onEvent = actions.onListEvent,
                    onOrder = { onPick(onScanlators) },
                )
            }

            FilterPage.DEFAULTS -> {
                DefaultItems(
                    settings = state.listSettings,
                    onPick = { event -> onPick { actions.onListEvent(event) } },
                )
            }
        }
    }
}

@Composable
private fun PageItem(
    page: FilterPage,
    onPage: (FilterPage) -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(page.title)) },
        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        onClick = { onPage(page) },
    )
}

// J2K's currentFilters(), which the button says and its dot stands for.
@ReadOnlyComposable
@Composable
private fun activeFilters(state: EntryUiState): String? {
    val parts =
        buildList {
            EntryChapterFilter.entries.forEach { filter ->
                val filterState = state.listSettings.stateOf(filter)

                if (filterState != ChapterTriState.ANY) add(stringResource(filter.label(filterState)))
            }

            if (state.scanlators.hidden.isNotEmpty()) add(stringResource(R.string.entry_scanlators))
        }

    return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
}

private val EntryListSettings.isLocal: Boolean
    get() = isLocalSort || isLocalFilter

internal fun EntryListSettings.stateOf(filter: EntryChapterFilter): ChapterTriState =
    when (filter) {
        EntryChapterFilter.UNREAD -> shown.unread
        EntryChapterFilter.DOWNLOADED -> shown.downloaded
        EntryChapterFilter.BOOKMARKED -> shown.bookmarked
    }

// A checked entry names what the list shows, so "all but these" needs no third kind of box.
internal fun EntryChapterFilter.label(state: ChapterTriState): Int {
    val isExcluding = state == ChapterTriState.EXCLUDE

    return when (this) {
        EntryChapterFilter.UNREAD -> {
            if (isExcluding) R.string.entry_filter_read else R.string.entry_filter_unread
        }

        EntryChapterFilter.DOWNLOADED -> {
            if (isExcluding) R.string.entry_filter_not_downloaded else R.string.entry_filter_downloaded
        }

        EntryChapterFilter.BOOKMARKED -> {
            if (isExcluding) R.string.entry_filter_not_bookmarked else R.string.entry_filter_bookmarked
        }
    }
}

@Preview
@Composable
private fun FilterMenuPreview() {
    TachiTheme(dynamicColor = false) {
        FilterMenuContent(
            state = EntryUiState(listSettings = EntryListSettings(isLocalSort = true)),
            suggestions = EntrySuggestions(),
            actions = EntryActions(),
            page = FilterPage.ROOT,
            onPage = {},
            onPick = {},
            onScanlators = {},
        )
    }
}
