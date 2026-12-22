package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.chapter.ChapterFilterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder

/** The next chapter of each work, chosen with the same global chapter defaults its own list starts from. */
internal suspend fun RecentsRepository.nextUnreadChapters(
    workIds: Collection<Long>,
    preferences: Preferences,
): Map<Long, RecentsChapter> =
    nextUnreadChapters(
        workIds = workIds,
        defaults =
            ChapterListSettings(
                sort = ChapterSortOrder.fromFlag(preferences.sortChapterOrder().get()),
                isDescending = preferences.chaptersDescAsDefault().get(),
                bookmarked = ChapterFilterFlags.bookmarked(preferences.filterChapterByBookmarked().get()),
            ),
        isSmartMergeGlobal = preferences.smartScanlatorMerge().get(),
    )
