package eu.kanade.tachiyomi.data.library.update

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.MANGA_HAS_UNREAD
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class LibraryUpdateSettingsMappingTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("library-settings-test-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    @Test
    fun `J2K defaults skip completed, unread and not started works and refresh covers`() {
        assertEquals(LibraryUpdateSettings(), preferences.libraryUpdateSettings())
    }

    @Test
    fun `restrictions and category lists map by value`() {
        preferences.libraryUpdateMangaRestriction().set(setOf(MANGA_HAS_UNREAD))
        preferences.libraryUpdateCategories().set(setOf("1", "2"))
        preferences.libraryUpdateCategoriesExclude().set(setOf("3", "not-an-id"))
        preferences.refreshCoversToo().set(false)

        assertEquals(
            LibraryUpdateSettings(
                isSkippingCompleted = false,
                isSkippingWithUnread = true,
                isSkippingNotStarted = false,
                includedCategories = setOf(1L, 2L),
                excludedCategories = setOf(3L),
                isRefreshingCovers = false,
            ),
            preferences.libraryUpdateSettings(),
        )
    }
}
