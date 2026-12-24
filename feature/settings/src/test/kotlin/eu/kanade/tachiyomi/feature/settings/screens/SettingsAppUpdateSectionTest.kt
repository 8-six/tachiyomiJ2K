package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsAppUpdateState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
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
@Config(qualifiers = "w452dp-h1600dp-450dpi", fontScale = 0.85f)
class SettingsAppUpdateSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    @Test
    fun `beta row asks for the warning while nightlies are off`() {
        show(SettingsUiState(appUpdate = SettingsAppUpdateState(isNightlyChecked = false)))

        composeRule.onNodeWithText(string(R.string.auto_update_app)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.check_for_beta_releases)).performClick()
        composeRule.onNodeWithText(string(R.string.update_to_nightly)).performClick()

        assertEquals(
            listOf(SettingsEvent.BetaWarningRequested, SettingsEvent.NightlyChanged(isEnabled = true)),
            events,
        )
    }

    // Narrow, with large text: where the button's room makes the summary wrap.
    @Test
    @Config(qualifiers = "w320dp-h640dp", fontScale = 1.3f)
    fun `switching off nightlies does not change the row's height`() {
        var state by mutableStateOf(SettingsUiState())

        composeRule.setContent {
            TachiTheme(dynamicColor = false) { SettingsAppUpdateContent(state = state, onEvent = {}) }
        }

        val row = composeRule.onNode(isToggleable() and hasText("Nightly", substring = true))
        val before = row.getUnclippedBoundsInRoot().height

        state =
            SettingsUiState(
                appUpdate = SettingsAppUpdateState(isNightlyChecked = false),
                modifiedKeys = setOf("check_for_nightly"),
            )
        composeRule.waitForIdle()

        assertEquals(before, row.getUnclippedBoundsInRoot().height)
    }

    @Test
    fun `beta row is off while nightlies are on`() {
        show(SettingsUiState())

        composeRule
        composeRule.onNodeWithText(string(R.string.try_new_features)).assertIsNotEnabled()
    }

    @Test
    fun `beta warning enrolls on ok`() {
        show(SettingsUiState(appUpdate = SettingsAppUpdateState(isBetaWarningVisible = true)))

        composeRule.onNodeWithTag(SETTINGS_BETA_WARNING_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(android.R.string.ok)).performClick()

        assertEquals(listOf<SettingsEvent>(SettingsEvent.BetaChanged(isEnabled = true)), events)
    }

    private fun show(state: SettingsUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAppUpdateContent(state = state, onEvent = { events += it })
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
