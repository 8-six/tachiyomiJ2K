package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The preferences the list of Recents reads, taken together so one change rebuilds it once. */
internal data class RecentsSettings(
    val kindFilter: RecentsKindFilter,
    val shown: Set<RecentsShown>,
    val isReadShown: Boolean,
    val isJoined: Boolean,
    val isSortedByFetch: Boolean,
    val isOutlineOnCovers: Boolean = true,
)

internal fun Preferences.recentsSettings(): Flow<RecentsSettings> =
    combine(
        flow = recentsContentType().changes(),
        flow2 = recentsHiddenContent().changes(),
        flow3 = showReadInAllRecents().changes(),
        flow4 = collapseGroupedUpdates().changes(),
        flow5 = sortFetchedTime().changes(),
    ) { kind, hidden, isReadShown, isJoined, isSortedByFetch ->
        RecentsSettings(
            kindFilter = RecentsKindFilter.fromPreference(kind),
            shown = RecentsShown.without(hidden),
            isReadShown = isReadShown,
            isJoined = isJoined,
            isSortedByFetch = isSortedByFetch,
        )
    }.combine(outlineOnCovers().changes()) { settings, isOutlined ->
        settings.copy(isOutlineOnCovers = isOutlined)
    }

internal fun Preferences.toggleRecentsContent(shown: RecentsShown) {
    val hidden = recentsHiddenContent()
    val stored = hidden.get()

    hidden.set(if (shown.stored in stored) stored - shown.stored else stored + shown.stored)
}
