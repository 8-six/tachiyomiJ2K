package eu.kanade.tachiyomi.data.entry

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryDetailsService
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.EntryMetadata
import eu.kanade.tachiyomi.feature.manga.state.EntrySyncResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CoverChoicePrefetchTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("prefetch-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val key = WorkKey(sourceId = 1L, path = "/work")
    private val trackers = Trackers()
    private val metadata = CachedEntryMetadata(delegate = trackers, clock = { 0L })
    private val downloaded = mutableListOf<String>()

    private fun prefetch(isWifi: Boolean) =
        CoverChoicePrefetch(
            metadata = metadata,
            preferences = preferences,
            network = { onlyOverWifi -> isWifi || !onlyOverWifi },
            download = downloaded::add,
        )

    @Test
    fun `the covers are fetched once and serve the editor`() =
        runTest {
            prefetch(isWifi = true).prefetch(key)
            metadata.lookup(key)

            assertEquals(listOf("https://example.org/cover.jpg"), downloaded)
            assertEquals(1, trackers.lookups)
        }

    @Test
    fun `the setting decides which networks may fetch`() =
        runTest {
            prefetch(isWifi = false).prefetch(key)
            preferences.precacheCoverChoices().set(0)
            prefetch(isWifi = true).prefetch(key)

            assertEquals(0, trackers.lookups)

            preferences.precacheCoverChoices().set(2)
            prefetch(isWifi = false).prefetch(key)

            assertEquals(1, trackers.lookups)
        }

    private class Trackers : EntryMetadata {
        var lookups = 0

        override suspend fun lookup(key: WorkKey): EntryLookup {
            lookups++

            return EntryLookup(
                fields = EntryLookupFields(),
                covers =
                    listOf(
                        EntryCoverChoice(
                            url = "https://example.org/cover.jpg",
                            service = "Tracker",
                            width = null,
                            height = null,
                            type = null,
                            index = null,
                            language = null,
                            note = null,
                        ),
                    ),
                offers = emptyList(),
                failures = emptyList(),
            )
        }

        override suspend fun cover(url: String): CoverChange = CoverChange.Keep

        override suspend fun services(key: WorkKey) = listOf(EntryDetailsService(id = 1, name = "Tracker"))

        override suspend fun sync(key: WorkKey) = EntrySyncResult.UNCHANGED

        override suspend fun follow(
            key: WorkKey,
            onAsked: () -> Unit,
        ) = false

        override suspend fun refreshTracking(key: WorkKey) = true
    }
}
