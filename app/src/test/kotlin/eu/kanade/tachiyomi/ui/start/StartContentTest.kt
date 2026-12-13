package eu.kanade.tachiyomi.ui.start

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Compose UI test on the JVM (Robolectric). No device or emulator. */
@RunWith(RobolectricTestRunner::class)
class StartContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clickingASectionSendsAnEvent() {
        val events = mutableListOf<StartEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StartContent(state = StartUiState(), onEvent = { events += it })
            }
        }

        composeRule.onNodeWithText("Library").performClick()

        assertEquals(listOf(StartEvent.SectionClicked(StartSection.Library)), events)
    }

    @Test
    fun theSelectedSectionIsMarkedSelected() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StartContent(state = StartUiState(selected = StartSection.Updates), onEvent = {})
            }
        }

        composeRule.onNodeWithText("Updates").assertIsSelected()
    }
}
