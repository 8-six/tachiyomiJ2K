package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterGroup
import eu.kanade.tachiyomi.feature.library.state.NO_FILTER_CHOICE

/** A chip of the filters and the menu it opens: [title] names it while none of [options] is picked. */
@Immutable
internal data class LibraryFilterMenu(
    val title: String,
    val options: List<LibraryFilterOption>,
    /** The filters with this one off. */
    val cleared: LibraryFilter,
) {
    val picked: LibraryFilterOption?
        get() = options.firstOrNull { option -> option.isPicked }
}

/** The filters in the order of the row. Series types and tracking show where the library has them. */
@Composable
internal fun libraryFilterMenus(choices: LibraryFilterChoices): List<LibraryFilterMenu> {
    val filter = choices.filter

    return listOfNotNull(
        LibraryFilterMenu(
            title = stringResource(R.string.library_filter_reading),
            options =
                stateOptions(group = LibraryFilterGroup.UNREAD_PROGRESS, filter = filter) +
                    stateOptions(group = LibraryFilterGroup.UNREAD, filter = filter),
            cleared = filter.copy(unread = UnreadFilter.IGNORE),
        ),
        stateMenu(title = R.string.library_downloads, group = LibraryFilterGroup.DOWNLOADED, filter = filter),
        kindMenu(filter),
        stateMenu(title = R.string.library_filter_publication, group = LibraryFilterGroup.COMPLETED, filter = filter),
        stateMenu(title = R.string.library_filter_bookmarked, group = LibraryFilterGroup.BOOKMARKED, filter = filter),
        if (choices.isTrackingShown) trackingMenu(choices) else null,
        if (choices.shownTypes.isNotEmpty()) seriesMenu(choices) else null,
    )
}

@Composable
private fun stateMenu(
    @StringRes title: Int,
    group: LibraryFilterGroup,
    filter: LibraryFilter,
): LibraryFilterMenu =
    LibraryFilterMenu(
        title = stringResource(title),
        options = stateOptions(group = group, filter = filter),
        cleared = group.pick(filter = filter, choice = NO_FILTER_CHOICE),
    )

@Composable
private fun stateOptions(
    group: LibraryFilterGroup,
    filter: LibraryFilter,
): List<LibraryFilterOption> =
    listOf(0, 1).map { choice ->
        LibraryFilterOption(
            label = stringResource(group.labelRes(choice)),
            isPicked = group.choiceIn(filter) == choice,
            filter = group.pick(filter = filter, choice = choice),
        )
    }

@Composable
private fun kindMenu(filter: LibraryFilter): LibraryFilterMenu =
    LibraryFilterMenu(
        title = stringResource(R.string.library_filter_kind),
        options =
            MediaKind.entries.map { kind ->
                LibraryFilterOption(
                    label = stringResource(kind.pluralLabel()),
                    isPicked = filter.mediaKind == kind,
                    filter = filter.copy(mediaKind = kind),
                )
            },
        cleared = filter.copy(mediaKind = null),
    )

@Composable
private fun trackingMenu(choices: LibraryFilterChoices): LibraryFilterMenu {
    val filter = choices.filter
    val isOneTracker = filter.trackerId != null && filter.tracked == FilterState.INCLUDE
    val anyTracker = stateOptions(group = LibraryFilterGroup.TRACKED, filter = filter.copy(trackerId = null))
    val trackers =
        choices.trackers.takeIf { trackers -> trackers.size > 1 }.orEmpty().map { tracker ->
            LibraryFilterOption(
                label = tracker.name,
                isPicked = isOneTracker && filter.trackerId == tracker.id,
                filter = filter.copy(tracked = FilterState.INCLUDE, trackerId = tracker.id),
            )
        }

    return LibraryFilterMenu(
        title = stringResource(R.string.library_filter_tracking),
        options =
            trackers.filter { option -> option.isPicked }.let { picked ->
                anyTracker.map { option -> option.copy(isPicked = option.isPicked && picked.isEmpty()) } + trackers
            },
        cleared = filter.copy(tracked = FilterState.IGNORE, trackerId = null),
    )
}

@Composable
private fun seriesMenu(choices: LibraryFilterChoices): LibraryFilterMenu {
    val filter = choices.filter

    return LibraryFilterMenu(
        title = stringResource(R.string.library_filter_series),
        options =
            choices.shownTypes.map { type ->
                LibraryFilterOption(
                    label = stringResource(seriesTypeLabel(type)),
                    isPicked = filter.seriesType == type,
                    filter = filter.copy(seriesType = type),
                )
            },
        cleared = filter.copy(seriesType = null),
    )
}
