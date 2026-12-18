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
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.readerRoute

/**
 * [requestFor] plus what needs the database: J2K's series shortcut opens the reader at the work's next unread
 * chapter, above its details, while "Series shortcuts open new chapters" is on. A work with every chapter read, or
 * one that is gone, opens its details as before.
 */
@Inject
class DeepLinkRequests(
    private val library: LibraryRepository,
    private val preferences: Preferences,
    private val sources: SourceRegistry,
) {
    suspend fun resolve(intent: DeepLinkIntent): MainRequest? {
        val request = requestFor(intent) { sourceId -> sources.get(sourceId)?.name }
        val entry = request?.run { routes.singleOrNull() } as? EntryRoute
        val isChapterOpened = intent.action == SHORTCUT_MANGA_BACK && preferences.openChapterInShortcuts().get()
        val reader = if (isChapterOpened && entry != null) chapterRoute(entry) else null

        return request?.let { shown -> shown.copy(routes = shown.routes + listOfNotNull(reader)) }
    }

    private suspend fun chapterRoute(entry: EntryRoute): NavKey? {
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

        return chapter?.let { next -> readerRoute(route = entry, chapterPath = next.path, kind = work.work.kind) }
    }
}
