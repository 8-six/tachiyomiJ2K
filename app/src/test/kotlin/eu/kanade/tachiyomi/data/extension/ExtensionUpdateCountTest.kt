package eu.kanade.tachiyomi.data.extension

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ExtensionUpdateCountTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferences =
        Preferences(
            AndroidPreferenceStore(context.getSharedPreferences("update-count", Context.MODE_PRIVATE)),
            PreferenceDefaults(),
        )

    @Test
    fun `the count follows the rows once a repository was read`() =
        runTest {
            val rows = MutableStateFlow(listOf(row("a", ExtensionState.INSTALLED)))
            val indexRead = MutableStateFlow(false)

            preferences.extensionUpdatesCount().set(2)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                keepExtensionUpdateCount(rows, indexRead, preferences)
            }

            assertEquals(2, preferences.extensionUpdatesCount().get())

            indexRead.value = true
            assertEquals(0, preferences.extensionUpdatesCount().get())

            rows.value = listOf(row("a", ExtensionState.HAS_UPDATE), row("b", ExtensionState.AVAILABLE))
            assertEquals(1, preferences.extensionUpdatesCount().get())
        }

    private fun row(
        id: String,
        state: ExtensionState,
    ): ExtensionInfo = ExtensionInfo(id = id, name = id, lang = "en", versionName = "1", state = state)
}
