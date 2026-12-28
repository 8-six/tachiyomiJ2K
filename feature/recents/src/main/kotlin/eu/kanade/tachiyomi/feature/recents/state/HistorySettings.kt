package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The preferences the History page reads, taken together so one change rebuilds once. */
internal data class HistorySettings(
    val grouping: GroupType,
    val kindFilter: RecentsKindFilter,
    val isCollapsedByDefault: Boolean,
    val isOutlineOnCovers: Boolean,
)

internal fun Preferences.historySettings(): Flow<HistorySettings> =
    combine(
        flow = groupChaptersHistory().changes(),
        flow2 = recentsContentType().changes(),
        flow3 = collapseGroupedHistory().changes(),
        flow4 = outlineOnCovers().changes(),
    ) { grouping, kind, isCollapsed, isOutlined ->
        HistorySettings(
            grouping = grouping,
            kindFilter = RecentsKindFilter.fromPreference(kind),
            isCollapsedByDefault = isCollapsed,
            isOutlineOnCovers = isOutlined,
        )
    }
