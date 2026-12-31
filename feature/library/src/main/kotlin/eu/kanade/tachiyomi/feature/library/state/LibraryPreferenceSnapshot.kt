package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySorting

@Immutable
data class LibraryPreferenceSnapshot(
    val filter: LibraryFilter = LibraryFilter(),
    val sorting: LibrarySorting = LibrarySorting(),
    val defaultCategoryOrder: String = "",
    val grouping: LibraryGrouping = LibraryGrouping.CATEGORY,
    val badgeSettings: LibraryBadgeSettings = LibraryBadgeSettings(),
    val display: LibraryDisplaySettings = LibraryDisplaySettings(),
    val collapsedCategoryIds: Set<Long> = emptySet(),
    val hiddenCategoryIds: Set<Long> = emptySet(),
    val collapsedDynamicGroups: Set<String> = emptySet(),
    val lastUsedCategoryOrder: Int = ALL_CATEGORY_ORDER,
    val isLastUsedCategoryAtTop: Boolean = true,
    val coverRatios: Map<Long, Float> = emptyMap(),
    val coverColors: Map<Long, LibraryCoverColors> = emptyMap(),
    val searchSuggestion: String? = null,
    val isSmartMergeEnabled: Boolean = true,
) {
    companion object {
        const val ALL_CATEGORY_ORDER = -1
    }
}
