package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The J2K preferences the Recents screen reads, taken together so one change rebuilds once. */
internal data class RecentsSettings(
    val kindFilter: RecentsKindFilter,
    val isTitleFirst: Boolean,
    val isRemoveButtonShown: Boolean,
    val isReadShown: Boolean,
)

internal fun Preferences.recentsSettings(): Flow<RecentsSettings> =
    combine(
        flow = recentsContentType().changes(),
        flow2 = showTitleFirstInRecents().changes(),
        flow3 = showRecentsRemHistory().changes(),
        flow4 = showReadInAllRecents().changes(),
    ) { kind, titleFirst, showRemove, showRead ->
        RecentsSettings(
            kindFilter = RecentsKindFilter.fromPreference(kind),
            isTitleFirst = titleFirst,
            isRemoveButtonShown = showRemove,
            isReadShown = showRead,
        )
    }
