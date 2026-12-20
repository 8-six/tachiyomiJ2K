package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The J2K preferences the Updates screen reads, taken together so one change rebuilds once. */
internal data class UpdatesSettings(
    val kindFilter: RecentsKindFilter,
    val isTitleFirst: Boolean,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
    val isUpdatedTimeShown: Boolean,
    val isSortedByFetch: Boolean,
    val isCollapsedByDefault: Boolean,
    val lastUpdatedAt: Long = 0L,
)

internal fun Preferences.updatesSettings(): Flow<UpdatesSettings> =
    combine(
        flow = recentsContentType().changes(),
        flow2 = showTitleFirstInRecents().changes(),
        flow3 = showUpdatedTime().changes(),
        flow4 = sortFetchedTime().changes(),
        flow5 = collapseGroupedUpdates().changes(),
    ) { kind, titleFirst, updatedTime, byFetch, collapsed ->
        UpdatesSettings(
            kindFilter = RecentsKindFilter.fromPreference(kind),
            isTitleFirst = titleFirst,
            isUpdatedTimeShown = updatedTime,
            isSortedByFetch = byFetch,
            isCollapsedByDefault = collapsed,
        )
    }.combine(
        combine(
            flow = uniformGrid().changes(),
            flow2 = outlineOnCovers().changes(),
        ) { isUniform, isOutlined -> isUniform to isOutlined },
    ) { settings, covers ->
        settings.copy(isUniformCovers = covers.first, isOutlineOnCovers = covers.second)
    }.combine(libraryUpdateLastTimestamp().changes()) { settings, lastUpdated ->
        settings.copy(lastUpdatedAt = lastUpdated)
    }
