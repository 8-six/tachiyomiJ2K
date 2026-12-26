package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.ui.navigation.DownloadsRoute
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.GlobalSearchRoute
import eu.kanade.tachiyomi.ui.navigation.ReposRoute
import eu.kanade.tachiyomi.ui.navigation.SettingsRoute
import eu.kanade.tachiyomi.ui.navigation.SourceRoute

// J2K's shortcut and search actions, kept so launcher shortcuts, Tasker setups and assistants made for J2K still work.
const val SHORTCUT_LIBRARY = "eu.kanade.tachiyomi.SHOW_LIBRARY"
const val SHORTCUT_RECENTS = "eu.kanade.tachiyomi.SHOW_RECENTS"
const val SHORTCUT_RECENTLY_UPDATED = "eu.kanade.tachiyomi.SHOW_RECENTLY_UPDATED"
const val SHORTCUT_RECENTLY_READ = "eu.kanade.tachiyomi.SHOW_RECENTLY_READ"
const val SHORTCUT_BROWSE = "eu.kanade.tachiyomi.SHOW_BROWSE"
const val SHORTCUT_DOWNLOADS = "eu.kanade.tachiyomi.SHOW_DOWNLOADS"
const val SHORTCUT_EXTENSIONS = "eu.kanade.tachiyomi.EXTENSIONS"
const val SHORTCUT_MANGA = "eu.kanade.tachiyomi.SHOW_MANGA"
const val SHORTCUT_MANGA_BACK = "eu.kanade.tachiyomi.SHOW_MANGA_BACK"
const val SHORTCUT_SOURCE = "eu.kanade.tachiyomi.SHOW_SOURCE"
const val INTENT_SEARCH = "eu.kanade.tachiyomi.SEARCH"
const val INTENT_SEARCH_QUERY = "query"

/** The package of the extension that opened the app for one of its own links. */
const val INTENT_SEARCH_FILTER = "filter"
const val GOOGLE_SEARCH_ACTION = "com.google.android.gms.actions.SEARCH_ACTION"

/** J2K's extra of BrowseSourceController and of the source search. */
const val EXTRA_SOURCE_ID = "sourceId"
const val EXTRA_SOURCE_NAME = "sourceName"
const val EXTRA_SOURCE_QUERY = "searchQuery"

/** A work is keyed by its source and its path here, where J2K used its database id. */
const val EXTRA_ENTRY_PATH = "entryPath"

/** The app update notification was tapped, so the update dialog should show. */
const val EXTRA_SHOW_APP_UPDATE = "showAppUpdate"

/** The chapter a new chapter notification opens in the reader. */
const val EXTRA_CHAPTER_PATH = "chapterPath"

/** A notification button, unlike a tap, leaves the notification in place, so the activity removes it. */
const val EXTRA_DISMISS_NEW_CHAPTERS = "dismissNewChapters"
const val EXTRA_UPDATE_ALL_EXTENSIONS = "eu.kanade.tachiyomi.UPDATE_ALL_EXTENSIONS"

private const val ACTION_APPLICATION_PREFERENCES = "android.intent.action.APPLICATION_PREFERENCES"
private const val ACTION_VIEW = "android.intent.action.VIEW"

private const val ACTION_SEARCH = "android.intent.action.SEARCH"
private const val ACTION_SEND = "android.intent.action.SEND"

/**
 * The screen [intent] opens, or null when it names none, such as the launcher's MAIN or a shortcut whose work or
 * source is missing. [sourceName] looks up a source the intent names by id only.
 */
fun requestFor(
    intent: DeepLinkIntent,
    sourceName: (Long) -> String? = { null },
): MainRequest? =
    when (intent.action) {
        ACTION_OPEN_UPDATES, SHORTCUT_RECENTLY_UPDATED -> MainRequest(MainDestination.UPDATES)

        SHORTCUT_LIBRARY -> MainRequest(MainDestination.LIBRARY)

        SHORTCUT_RECENTS -> MainRequest(MainDestination.RECENTS_GROUPED)

        SHORTCUT_RECENTLY_READ -> MainRequest(MainDestination.HISTORY)

        SHORTCUT_BROWSE -> MainRequest(MainDestination.BROWSE)

        SHORTCUT_EXTENSIONS -> extensionsRequest(intent)

        ACTION_APPLICATION_PREFERENCES -> MainRequest(MainDestination.LIBRARY, listOf(SettingsRoute()))

        ACTION_VIEW -> repoRequest(intent.repoUrl)

        // J2K shows the queue as a sheet over Recents.
        SHORTCUT_DOWNLOADS -> MainRequest(MainDestination.RECENTS_GROUPED, listOf(DownloadsRoute))

        SHORTCUT_MANGA, SHORTCUT_MANGA_BACK -> entryRequest(intent)

        SHORTCUT_SOURCE -> sourceRequest(intent, sourceName)

        INTENT_SEARCH, ACTION_SEARCH, ACTION_SEND, GOOGLE_SEARCH_ACTION -> searchRequest(intent, sourceName)

        else -> null
    }

private fun extensionsRequest(intent: DeepLinkIntent): MainRequest =
    MainRequest(MainDestination.BROWSE, extensions = BrowseExtensionsRequest(intent.isUpdateAllExtensions))

private fun repoRequest(url: String?): MainRequest? =
    url?.let { address ->
        val routes = listOf(ReposRoute(addUrl = address))

        MainRequest(MainDestination.BROWSE, routes, extensions = BrowseExtensionsRequest())
    }

private fun entryRequest(intent: DeepLinkIntent): MainRequest? {
    val sourceId = intent.sourceId
    val path = intent.entryPath?.takeIf(String::isNotBlank)

    return if (sourceId != null && path != null) {
        MainRequest(MainDestination.LIBRARY, listOf(EntryRoute(sourceId = sourceId, path = path)))
    } else {
        null
    }
}

private fun sourceRequest(
    intent: DeepLinkIntent,
    sourceName: (Long) -> String?,
): MainRequest? {
    val sourceId = intent.sourceId
    val name = sourceId?.let { id -> intent.sourceName ?: sourceName(id) }

    return if (sourceId != null && name != null) {
        val query = intent.query?.takeIf(String::isNotBlank)
        val search = query?.let { text -> SearchHistoryEntry(id = 0, query = text, sourceId = sourceId, name = name) }

        MainRequest(MainDestination.BROWSE, listOf(SourceRoute(sourceId = sourceId, name = name, search = search)))
    } else {
        null
    }
}

// A search that names an installed source runs there; one without a query is no search.
private fun searchRequest(
    intent: DeepLinkIntent,
    sourceName: (Long) -> String?,
): MainRequest? {
    val isInstalled = intent.sourceId?.let(sourceName) != null

    return if (isInstalled && !intent.query.isNullOrBlank()) {
        sourceRequest(intent, sourceName)
    } else {
        globalSearchRequest(intent)
    }
}

private fun globalSearchRequest(intent: DeepLinkIntent): MainRequest? =
    intent.query?.trim()?.takeIf(String::isNotEmpty)?.let { text ->
        val route = GlobalSearchRoute(query = text, extensionFilter = intent.extensionFilter)

        MainRequest(MainDestination.BROWSE, listOf(route))
    }

/**
 * The text J2K offers to the installed extensions before it searches: shared, typed into a system search, or a
 * cubari.moe link that was opened.
 */
fun DeepLinkIntent.textForExtensions(): String? =
    query?.run { trim() }.takeIf { text ->
        !text.isNullOrEmpty() && action in setOf(ACTION_SEARCH, ACTION_SEND, ACTION_VIEW, GOOGLE_SEARCH_ACTION)
    }
