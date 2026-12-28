package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class RecentsUiState(
    val today: LocalDate,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    /** What is predicted for the day after [today]. */
    val tomorrow: List<UpcomingRelease> = emptyList(),
    val days: List<RecentsDay> = emptyList(),
    val hasMore: Boolean = false,
    /** How many rows were read, which grows with each [RecentsEvent.LoadMore]. */
    val readLimit: Int = 0,
    val query: String = "",
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    /** Without a novel there is no type to choose. */
    val hasNovels: Boolean = false,
    val shown: Set<RecentsShown> = RecentsShown.entries.toSet(),
    val isReadShown: Boolean = false,
    /** The chapters a work got in one day stand in one line. */
    val isJoined: Boolean = false,
    val isOutlineOnCovers: Boolean = true,
    /** The items and the [TOMORROW_KEY] row the user opened. */
    val openKeys: Set<String> = emptySet(),
    val downloads: RecentsDownloadButtons = RecentsDownloadButtons(),
    val queue: RecentsQueue? = null,
    /** The one-time tip that a row can be swiped. */
    val isSwipeTipPending: Boolean = false,
    /** Shown once, then cleared with [RecentsEvent.LibraryUpdateNoticeShown]. */
    val libraryUpdateNotice: RecentsLibraryNotice? = null,
) {
    val isEmpty: Boolean
        get() = days.isEmpty() && tomorrow.isEmpty()

    val isSwipeTipShown: Boolean
        get() = isSwipeTipPending && days.isNotEmpty()

    val isFiltered: Boolean
        get() = kindFilter != RecentsKindFilter.ALL || shown.size < RecentsShown.entries.size
}

internal const val TOMORROW_KEY = "tomorrow"

/** The part of an event that the state answers alone; the rest comes back from the data and the preferences. */
internal fun RecentsUiState.reduce(event: RecentsEvent): RecentsUiState =
    when (event) {
        is RecentsEvent.ItemToggled -> {
            copy(openKeys = if (event.key in openKeys) openKeys - event.key else openKeys + event.key)
        }

        RecentsEvent.SwipeTipDismissed -> {
            copy(isSwipeTipPending = false)
        }

        RecentsEvent.LibraryUpdateNoticeShown -> {
            copy(libraryUpdateNotice = null)
        }

        is RecentsEvent.QueryChanged,
        is RecentsEvent.KindPicked,
        is RecentsEvent.ShownToggled,
        RecentsEvent.ReadToggled,
        RecentsEvent.LoadMore,
        RecentsEvent.Resumed,
        is RecentsEvent.ReadChanged,
        is RecentsEvent.DownloadsRequested,
        RecentsEvent.LibraryUpdateRequested,
        RecentsEvent.LibraryUpdateCancelled,
        -> {
            this
        }
    }
