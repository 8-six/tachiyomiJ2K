package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SettingsPreferenceChangesTest {
    @Test
    fun `the settings are read once at the start and once for each change`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val shared = context.getSharedPreferences("settings-changes", Context.MODE_PRIVATE)
            val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
            val heard = mutableListOf<Unit>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    SettingsPreferenceBindings(preferences).changes().toList(heard)
                }

            assertEquals(1, heard.size)

            preferences.backReturnsToStart().set(!preferences.backReturnsToStart().get())
            shadowOf(Looper.getMainLooper()).idle()

            assertEquals(2, heard.size)
            job.cancel()
        }
}
