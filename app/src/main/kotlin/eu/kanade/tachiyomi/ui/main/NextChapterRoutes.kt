package eu.kanade.tachiyomi.ui.main

import androidx.navigation3.runtime.NavKey
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.shortcut.shortcutChapter
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.ReaderTransition
import eu.kanade.tachiyomi.ui.navigation.readerRoute

/**
 * The reader at a work's next unread chapter, as J2K's `getNextUnreadChapter`: a series shortcut and the library's
 * play button open it. Null when every chapter is read or the work is gone, so the caller opens the details.
 */
@Inject
class NextChapterRoutes(
    private val library: LibraryRepository,
    private val preferences: Preferences,
) {
    /** The reader at [chapterPath], or null when the work is gone. */
    suspend fun routeTo(
        entry: EntryRoute,
        chapterPath: String,
        transition: ReaderTransition? = null,
    ): NavKey? {
        val work = library.getWork(WorkKey(sourceId = entry.sourceId, path = entry.path))

        return work
            ?.takeIf { stored -> stored.chapters.any { chapter -> chapter.path == chapterPath } }
            ?.let { stored ->
                readerRoute(
                    route = entry,
                    chapterPath = chapterPath,
                    kind = stored.work.kind,
                    transition = transition,
                )
            }
    }

    suspend fun routeFor(
        entry: EntryRoute,
        transition: ReaderTransition? = null,
    ): NavKey? {
        val key = WorkKey(sourceId = entry.sourceId, path = entry.path)
        val work = library.getWork(key)
        val metadata = library.getWorkMetadata(key)

        if (work == null || metadata == null) return null

        val defaults = ChapterListSettings(sort = ChapterSortOrder.fromFlag(preferences.sortChapterOrder().get()))
        val chapter =
            shortcutChapter(
                chapters = work.chapters,
                sort = ChapterFlags.settings(flags = metadata.chapterFlags, defaults = defaults).sort,
                scanlators =
                    ScanlatorSettings.fromStored(
                        hidden = metadata.filteredScanlators,
                        priority = metadata.scanlatorPriority,
                        mergeMode = metadata.smartMergeMode,
                    ),
                isSmartMergeGlobal = preferences.smartScanlatorMerge().get(),
            )

        return chapter?.let { next ->
            readerRoute(
                route = entry,
                chapterPath = next.path,
                kind = work.work.kind,
                transition = transition,
            )
        }
    }
}
