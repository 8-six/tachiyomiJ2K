package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.GroupType

/** The J2K Recents display options, as the options sheet shows them. */
@Immutable
data class RecentsOptions(
    val isRemoveButtonShown: Boolean = true,
    val isReadShownInAll: Boolean = true,
    val isTitleFirst: Boolean = false,
    val historyGrouping: GroupType = GroupType.ByWeek,
    val isHistoryCollapsed: Boolean = true,
    val isUpdatedTimeShown: Boolean = false,
    val isSortedByFetch: Boolean = false,
    val isUpdatesCollapsed: Boolean = false,
)
