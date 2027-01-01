package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.state.search
import eu.kanade.tachiyomi.feature.tracking.state.TrackerAccount
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginKind
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class TrackingSearchEntriesTest {
    private val state =
        TrackersUiState(
            services =
                listOf(
                    account(syncId = 1, name = "MyAnimeList", isLogged = true, username = "reader"),
                    account(syncId = 2, name = "AniList", isLogged = false),
                ),
            enhanced = listOf(account(syncId = 6, name = "Komga", isLogged = true, kind = TrackerLoginKind.ENHANCED)),
        )

    private val entries
        get() = trackingSearchEntries(RuntimeEnvironment.getApplication().resources, state).entries

    @Test
    fun `a tracker is found by its name and by who is logged in`() {
        val hit = entries.search("myanimelist").first()

        assertEquals("Logged in as reader", hit.value)
        assertEquals("Tracking > Services", hit.breadcrumb)
        assertEquals(SettingsRoute(SettingsSection.TRACKING, hit.key), settingsSearchRoute(hit.section, hit.key))
        assertTrue("AniList" in entries.search("not logged in").map { it.title })
        assertEquals("Tracking > Enhanced services", entries.search("komga").first().breadcrumb)
    }

    @Test
    fun `a tracker details row opens that page`() {
        val hit = entries.search("keep details in sync").first()

        assertEquals("Tracking > Tracker details > When to sync", hit.breadcrumb)
        assertEquals(TrackerDetailsRoute, settingsSearchRoute(hit.section, hit.key))
    }

    @Test
    fun `every switch of the details page is indexed and no key repeats`() {
        val keys = entries.mapNotNull { entry -> entry.key }

        assertEquals(keys.size, keys.toSet().size)
        assertTrue(TrackerDetailsSwitch.entries.all { switch -> keys.any { key -> key.endsWith("/${switch.key}") } })
    }

    @Test
    @Config(qualifiers = "pt-rBR")
    fun `the portuguese rows are found in portuguese`() {
        assertEquals("Rastreamento > Serviços", entries.single { it.title == "AniList" }.breadcrumb)
    }

    private fun account(
        syncId: Int,
        name: String,
        isLogged: Boolean,
        username: String = "",
        kind: TrackerLoginKind = TrackerLoginKind.BROWSER,
    ) = TrackerAccount(syncId = syncId, name = name, loginKind = kind, isLogged = isLogged, username = username)
}
