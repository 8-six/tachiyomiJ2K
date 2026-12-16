package eu.kanade.tachiyomi.di

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.core.download.DownloadConcurrency
import eu.kanade.tachiyomi.core.download.DownloadFormat
import eu.kanade.tachiyomi.core.download.TallImageSplitter
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DownloadBindingsTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("download-bindings-test-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    @Test
    fun `concurrency uses valid preferences`() {
        preferences.numberOfConcurrentSourceDownloads().set(3)
        preferences.numberOfConcurrentPageDownloads().set(7)

        assertEquals(
            DownloadConcurrency(maxConcurrentSources = 3, maxConcurrentPages = 7),
            downloadConcurrency(preferences),
        )
    }

    @Test
    fun `concurrency clamps invalid preferences to defaults`() {
        preferences.numberOfConcurrentSourceDownloads().set(0)
        preferences.numberOfConcurrentPageDownloads().set(99)

        assertEquals(
            DownloadConcurrency(
                maxConcurrentSources = DownloadConcurrency.DEFAULT_MAX_CONCURRENT_SOURCES,
                maxConcurrentPages = DownloadConcurrency.DEFAULT_MAX_CONCURRENT_PAGES,
            ),
            downloadConcurrency(preferences),
        )
    }

    @Test
    fun `options follow cbz and tall split preferences`() {
        val splitter = TallImageSplitter { true }

        preferences.saveChaptersAsCBZ().set(false)
        assertEquals(DownloadFormat.DIRECTORY, downloadOptions(preferences, splitter).format)

        preferences.saveChaptersAsCBZ().set(true)
        assertEquals(DownloadFormat.CBZ, downloadOptions(preferences, splitter).format)
        assertEquals(splitter, downloadOptions(preferences, splitter).tallImageSplitter)
    }
}
