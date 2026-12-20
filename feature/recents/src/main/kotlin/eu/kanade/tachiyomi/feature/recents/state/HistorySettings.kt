package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The J2K preferences the History screen reads, taken together so one change rebuilds once. */
internal data class HistorySettings(
    val grouping: GroupType,
    val kindFilter: RecentsKindFilter,
    val isTitleFirst: Boolean,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
    val isRemoveButtonShown: Boolean,
    val isCollapsedByDefault: Boolean,
)

internal fun Preferences.historySettings(): Flow<HistorySettings> =
    combine(
        flow = groupChaptersHistory().changes(),
        flow2 = recentsContentType().changes(),
        flow3 = showTitleFirstInRecents().changes(),
        flow4 = showRecentsRemHistory().changes(),
        flow5 = collapseGroupedHistory().changes(),
    ) { grouping, kind, titleFirst, showRemove, collapsed ->
        HistorySettings(
            grouping = grouping,
            kindFilter = RecentsKindFilter.fromPreference(kind),
            isTitleFirst = titleFirst,
            isRemoveButtonShown = showRemove,
            isCollapsedByDefault = collapsed,
        )
    }.combine(
        combine(
            flow = uniformGrid().changes(),
            flow2 = outlineOnCovers().changes(),
        ) { isUniform, isOutlined -> isUniform to isOutlined },
    ) { settings, covers ->
        settings.copy(isUniformCovers = covers.first, isOutlineOnCovers = covers.second)
    }
