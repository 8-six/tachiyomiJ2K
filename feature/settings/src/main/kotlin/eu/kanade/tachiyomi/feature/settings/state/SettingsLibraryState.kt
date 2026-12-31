package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.core.preferences.MANGA_HAS_UNREAD
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_COMPLETED
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_READ

/** J2K's "last used" default category; -1 is "always ask" and 0 the default category. */
const val DEFAULT_CATEGORY_LAST_USED = -2
const val DEFAULT_CATEGORY_ALWAYS_ASK = -1

/** The Library page. The defaults are J2K's, so `SettingsLibraryState()` also tells the page each default. */
@Immutable
data class SettingsLibraryState(
    val isRemovingArticles: Boolean = false,
    val chapterNameFormat: Int = 0,
    val autoReread: Int = 0,
    val isSmartScanlatorMerge: Boolean = true,
    val isSearchSuggestionsShown: Boolean = false,
    val markDuplicateRead: Set<String> = emptySet(),
    val isSubcategoryIncluded: Boolean = false,
    val defaultCategory: Int = DEFAULT_CATEGORY_LAST_USED,
    val isSearchInAllCategories: Boolean = false,
    val isEmptyCategoryShownInFilter: Boolean = false,
    val isDynamicCollapsedAtBottom: Boolean = false,
    /** Hours between automatic updates; 0 is manual. */
    val updateInterval: Int = 24,
    val updateDeviceRestrictions: Set<String> = setOf(DEVICE_ONLY_ON_WIFI),
    val updateEntryRestrictions: Set<String> = setOf(MANGA_HAS_UNREAD, MANGA_NON_COMPLETED, MANGA_NON_READ),
    /** Category ids as J2K stores them, as strings. */
    val updateCategories: Set<String> = emptySet(),
    val updateCategoriesExcluded: Set<String> = emptySet(),
    val isRefreshingCovers: Boolean = true,
    val isWebhookEnabled: Boolean = false,
    val webhookUrl: String = "",
    val categories: List<SettingsLibraryCategory> = emptyList(),
) {
    // J2K shows the subcategory switch only once a category has a parent.
    val hasSubcategories: Boolean
        get() = categories.any { category -> category.isSubcategory }
}
