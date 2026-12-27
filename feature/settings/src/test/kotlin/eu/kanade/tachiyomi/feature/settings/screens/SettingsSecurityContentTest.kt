package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsSecurityState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h1200dp-450dpi", fontScale = 0.85f)
class SettingsSecurityContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    @Test
    fun `lock when idle shows only once require unlock is on, as in j2k`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.lock_with_biometrics)).assertExists()
        composeRule.onNodeWithText(string(R.string.lock_when_idle)).assertDoesNotExist()

        composeRule.onNodeWithText(string(R.string.lock_with_biometrics)).performClick()

        assertEquals(listOf(SettingsEvent.AppLockChanged(isEnabled = true)), events)
    }

    @Test
    fun `lock when idle sends j2k's minutes`() {
        show(SettingsUiState(security = SettingsSecurityState(isAppLockEnabled = true)))

        composeRule.onNodeWithText(string(R.string.lock_when_idle)).performClick()
        composeRule.onNodeWithText(plural(id = R.plurals.after_minutes, count = 5)).performClick()
        composeRule.onNodeWithText(string(R.string.lock_when_idle)).performClick()
        composeRule.onNodeWithText(string(R.string.never)).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(SettingsEvent.LockAfterChanged(5), SettingsEvent.LockAfterChanged(-1)), events)
    }

    @Test
    fun `a device without a screen lock hides the lock rows`() {
        show(SettingsUiState(security = SettingsSecurityState(isAppLockEnabled = true)), isAppLockSupported = false)

        composeRule.onNodeWithText(string(R.string.lock_with_biometrics)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.lock_when_idle)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.secure_screen)).assertExists()
    }

    @Test
    fun `secure screen picks one of j2k's three modes`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.secure_screen)).performClick()
        composeRule.onNodeWithText(string(R.string.always)).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(SettingsEvent.SecureScreenChanged(PreferenceValues.SecureScreenMode.ALWAYS)), events)
    }

    private fun show(
        state: SettingsUiState,
        isAppLockSupported: Boolean = true,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsSecurityContent(
                    state = state,
                    onEvent = { event -> events += event },
                    onBack = {},
                    isAppLockSupported = isAppLockSupported,
                )
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)

    private fun plural(
        id: Int,
        count: Int,
    ): String = RuntimeEnvironment.getApplication().resources.getQuantityString(id, count, count)
}
