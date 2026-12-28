package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.ui.navigation.DownloadsRoute
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.GlobalSearchRoute
import eu.kanade.tachiyomi.ui.navigation.HistoryRoute
import eu.kanade.tachiyomi.ui.navigation.ReposRoute
import eu.kanade.tachiyomi.ui.navigation.SettingsRoute
import eu.kanade.tachiyomi.ui.navigation.SourceRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DeepLinksTest {
    @Test
    fun `j2k tab shortcuts open their tab with nothing above it`() {
        assertEquals(MainRequest(MainDestination.LIBRARY), requestFor(DeepLinkIntent(SHORTCUT_LIBRARY)))
        assertEquals(MainRequest(MainDestination.RECENTS), requestFor(DeepLinkIntent(SHORTCUT_RECENTS)))
        assertEquals(MainRequest(MainDestination.RECENTS), requestFor(DeepLinkIntent(SHORTCUT_RECENTLY_UPDATED)))
        assertEquals(MainRequest(MainDestination.RECENTS), requestFor(DeepLinkIntent(ACTION_OPEN_UPDATES)))
        assertEquals(MainRequest(MainDestination.BROWSE), requestFor(DeepLinkIntent(SHORTCUT_BROWSE)))
    }

    @Test
    fun `the history and the downloads open above their tab and extensions are a tab`() {
        assertEquals(
            MainRequest(MainDestination.RECENTS, listOf(HistoryRoute)),
            requestFor(DeepLinkIntent(SHORTCUT_RECENTLY_READ)),
        )
        assertEquals(
            MainRequest(MainDestination.RECENTS, listOf(DownloadsRoute)),
            requestFor(DeepLinkIntent(SHORTCUT_DOWNLOADS)),
        )
        assertEquals(
            MainRequest(MainDestination.EXTENSIONS),
            requestFor(DeepLinkIntent(SHORTCUT_EXTENSIONS)),
        )
    }

    @Test
    fun `a work shortcut opens its details over the library and needs both source and path`() {
        val intent = DeepLinkIntent(SHORTCUT_MANGA_BACK, sourceId = 7L, entryPath = "/manga/1")

        assertEquals(
            MainRequest(MainDestination.LIBRARY, listOf(EntryRoute(sourceId = 7L, path = "/manga/1"))),
            requestFor(intent),
        )
        assertNull(requestFor(DeepLinkIntent(SHORTCUT_MANGA, sourceId = 7L)))
        assertNull(requestFor(DeepLinkIntent(SHORTCUT_MANGA, sourceId = 7L, entryPath = " ")))
        assertNull(requestFor(DeepLinkIntent(SHORTCUT_MANGA, entryPath = "/manga/1")))
    }

    @Test
    fun `a source shortcut takes its name from the intent or the registry and can search`() {
        assertEquals(
            MainRequest(MainDestination.BROWSE, listOf(SourceRoute(sourceId = 3L, name = "Kept"))),
            requestFor(DeepLinkIntent(SHORTCUT_SOURCE, sourceId = 3L, sourceName = "Kept")) { "Registry" },
        )
        assertEquals(
            MainRequest(
                MainDestination.BROWSE,
                listOf(
                    SourceRoute(
                        sourceId = 3L,
                        name = "Registry",
                        search = SearchHistoryEntry(id = 0, query = "one", sourceId = 3L, name = "Registry"),
                    ),
                ),
            ),
            requestFor(DeepLinkIntent(SHORTCUT_SOURCE, query = "one", sourceId = 3L)) { "Registry" },
        )
        assertNull(requestFor(DeepLinkIntent(SHORTCUT_SOURCE, sourceId = 3L)))
        assertNull(requestFor(DeepLinkIntent(SHORTCUT_SOURCE)))
    }

    @Test
    fun `search actions open global search with the trimmed query`() {
        val expected = MainRequest(MainDestination.BROWSE, listOf(GlobalSearchRoute("one piece")))

        assertEquals(expected, requestFor(DeepLinkIntent(INTENT_SEARCH, query = " one piece ")))
        assertEquals(expected, requestFor(DeepLinkIntent("android.intent.action.SEARCH", query = "one piece")))
        assertEquals(expected, requestFor(DeepLinkIntent("android.intent.action.SEND", query = "one piece")))
        assertEquals(expected, requestFor(DeepLinkIntent(GOOGLE_SEARCH_ACTION, query = "one piece")))
        assertNull(requestFor(DeepLinkIntent(INTENT_SEARCH, query = "  ")))
        assertNull(requestFor(DeepLinkIntent("android.intent.action.SEARCH")))
    }

    @Test
    fun `a search that names an installed source runs in it, else in every source`() {
        val link = DeepLinkIntent(action = INTENT_SEARCH, query = "one", sourceId = 3L, sourceName = "Kept")
        val search = SearchHistoryEntry(id = 0, query = "one", sourceId = 3L, name = "Kept")

        assertEquals(
            MainRequest(
                MainDestination.BROWSE,
                listOf(SourceRoute(sourceId = 3L, name = "Kept", search = search)),
            ),
            requestFor(link) { "Registry" },
        )
        assertEquals(MainRequest(MainDestination.BROWSE, listOf(GlobalSearchRoute("one"))), requestFor(link))
        assertNull(requestFor(link.copy(query = " ")) { "Registry" })
    }

    @Test
    fun `the filter extra limits the global search to one extension`() {
        val link = DeepLinkIntent(INTENT_SEARCH, query = "id:7", extensionFilter = "pkg.mangadex")
        val route = GlobalSearchRoute(query = "id:7", extensionFilter = "pkg.mangadex")

        assertEquals(MainRequest(MainDestination.BROWSE, listOf(route)), requestFor(link))
    }

    @Test
    fun `only shared text and system searches are offered to extensions`() {
        val send = "android.intent.action.SEND"

        assertEquals("https://a.b/1", DeepLinkIntent(send, query = " https://a.b/1 ").textForExtensions())
        assertEquals("one", DeepLinkIntent(GOOGLE_SEARCH_ACTION, query = "one").textForExtensions())
        assertNull(DeepLinkIntent(INTENT_SEARCH, query = "one").textForExtensions())
        assertNull(DeepLinkIntent(send, query = " ").textForExtensions())
    }

    @Test
    fun `an intent that names no screen opens nothing`() {
        assertNull(requestFor(DeepLinkIntent("android.intent.action.MAIN")))
        assertNull(requestFor(DeepLinkIntent(null)))
    }

    @Test
    fun `the system's app preferences link opens Settings`() {
        val request = requestFor(DeepLinkIntent(action = "android.intent.action.APPLICATION_PREFERENCES"))

        assertEquals(MainRequest(MainDestination.LIBRARY, listOf(SettingsRoute())), request)
    }

    @Test
    fun `a shared repository link opens the repositories with the address filled in`() {
        val link = DeepLinkIntent(action = "android.intent.action.VIEW", repoUrl = "https://example.org/index.min.json")
        val routes = listOf(ReposRoute(addUrl = "https://example.org/index.min.json"))

        val asked = MainRequest(MainDestination.EXTENSIONS, routes)

        assertEquals(asked, requestFor(link))
    }
}
