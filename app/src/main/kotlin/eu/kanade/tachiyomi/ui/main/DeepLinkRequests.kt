package eu.kanade.tachiyomi.ui.main

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.ui.navigation.EntryRoute

/**
 * [requestFor] plus what needs the database: J2K's series shortcut opens the reader at the work's next unread
 * chapter, above its details, while "Series shortcuts open new chapters" is on. A work with every chapter read, or
 * one that is gone, opens its details as before.
 */
@Inject
class DeepLinkRequests(
    private val preferences: Preferences,
    private val sources: SourceRegistry,
    private val nextChapters: NextChapterRoutes,
) {
    suspend fun resolve(intent: DeepLinkIntent): MainRequest? {
        val request = requestFor(intent) { sourceId -> sources.get(sourceId)?.name }
        val entry = request?.run { routes.singleOrNull() } as? EntryRoute
        val isChapterOpened = intent.action == SHORTCUT_MANGA_BACK && preferences.openChapterInShortcuts().get()
        val chapterPath = intent.chapterPath
        val reader =
            when {
                entry == null -> null
                chapterPath != null -> nextChapters.routeTo(entry = entry, chapterPath = chapterPath)
                isChapterOpened -> nextChapters.routeFor(entry)
                else -> null
            }

        return request?.let { shown -> shown.copy(routes = shown.routes + listOfNotNull(reader)) }
    }
}
