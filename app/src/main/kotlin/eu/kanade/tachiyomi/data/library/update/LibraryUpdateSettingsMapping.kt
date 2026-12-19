package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.preferences.MANGA_HAS_UNREAD
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_COMPLETED
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_READ
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings

fun Preferences.libraryUpdateSettings(): LibraryUpdateSettings {
    val restrictions = libraryUpdateMangaRestriction().get()

    return LibraryUpdateSettings(
        isSkippingCompleted = MANGA_NON_COMPLETED in restrictions,
        isSkippingWithUnread = MANGA_HAS_UNREAD in restrictions,
        isSkippingNotStarted = MANGA_NON_READ in restrictions,
        includedCategories = libraryUpdateCategories().categoryIds(),
        excludedCategories = libraryUpdateCategoriesExclude().categoryIds(),
        isRefreshingCovers = refreshCoversToo().get(),
    )
}

// J2K keeps category ids as strings; an id that does not parse names no category.
internal fun Preference<Set<String>>.categoryIds(): Set<Long> =
    get().mapNotNullTo(mutableSetOf()) { id -> id.toLongOrNull() }
