package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls

/** The J2K Recents display options, as the options sheet shows them. */
@Immutable
data class RecentsOptions(
    val downloadButtons: ShowRecentsDls = ShowRecentsDls.All,
    val isRemoveButtonShown: Boolean = true,
    val isReadShownInAll: Boolean = true,
    val isTitleFirst: Boolean = false,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
    val historyGrouping: GroupType = GroupType.ByWeek,
    val isHistoryCollapsed: Boolean = true,
    val isUpdatedTimeShown: Boolean = false,
    val isSortedByFetch: Boolean = false,
    val isUpdatesCollapsed: Boolean = false,
)
