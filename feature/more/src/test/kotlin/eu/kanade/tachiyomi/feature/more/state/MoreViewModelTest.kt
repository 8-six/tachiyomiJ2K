package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class MoreViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val store = FakePreferenceStore()
    private val preferences = Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false))

    @Test
    fun `incognito follows and writes the preference`() =
        runTest(main.testDispatcher) {
            val viewModel = MoreViewModel(preferences)

            advanceUntilIdle()

            assertFalse(viewModel.state.value.isIncognito)

            viewModel.setIncognito(isEnabled = true)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isIncognito)
            assertEquals(true, store.raw()[PreferenceKeys.INCOGNITO_MODE])
        }
}
