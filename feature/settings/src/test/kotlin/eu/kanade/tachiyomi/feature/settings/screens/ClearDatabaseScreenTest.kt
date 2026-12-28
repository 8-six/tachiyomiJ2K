package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.CLEAR_DATABASE_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.settings.components.CLEAR_DATABASE_KEEP_READ_TAG
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseEvent
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSource
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.core.ui.R as UiR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ClearDatabaseScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<ClearDatabaseEvent>()

    @Test
    fun `rows toggle and the selection actions are sent`() {
        show(ClearDatabaseUiState(isLoading = false, sources = SOURCES))

        composeRule
            .onNodeWithTag("clear_database_source_1")
            .assertIsOff()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithContentDescription(string(UiR.string.ui_select_all)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.clear_database_select_inverse)).performClick()
        composeRule.onNodeWithContentDescription(string(UiR.string.ui_more_options)).performClick()
        composeRule.onNodeWithText(string(R.string.select_uninstalled_sources)).performClick()

        assertEquals(
            listOf(
                ClearDatabaseEvent.Toggle(1L),
                ClearDatabaseEvent.SelectAll,
                ClearDatabaseEvent.SelectInverse,
                ClearDatabaseEvent.SelectUninstalled,
            ),
            events,
        )
        assertTrue(composeRule.onAllNodes(hasTestTag(CLEAR_DATABASE_FAB_TAG)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `the fab asks to clear and the dialog keeps read entries by default`() {
        show(ClearDatabaseUiState(isLoading = false, sources = SOURCES, selected = setOf(1L), isConfirmVisible = true))

        composeRule.onNodeWithTag("clear_database_source_1").assertIsOn()
        composeRule.onNodeWithText("Clear data of 1 source?").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.clear_database_confirmation)).assertIsDisplayed()
        composeRule.onNodeWithTag(CLEAR_DATABASE_KEEP_READ_TAG).assertIsOn().performClick()
        composeRule.onNodeWithTag(CLEAR_DATABASE_CONFIRM_TAG).performClick()

        assertEquals(
            listOf(ClearDatabaseEvent.KeepReadChanged(isKeepingRead = false), ClearDatabaseEvent.ClearConfirmed),
            events,
        )
    }

    @Test
    fun `the fab shows once a source is selected`() {
        show(ClearDatabaseUiState(isLoading = false, sources = SOURCES, selected = setOf(2L)))

        composeRule.onNodeWithTag(CLEAR_DATABASE_FAB_TAG).assertIsDisplayed().performClick()

        assertEquals(listOf(ClearDatabaseEvent.ClearRequested), events)
    }

    @Test
    fun `an empty database shows database clean`() {
        show(ClearDatabaseUiState(isLoading = false))

        composeRule.onNodeWithTag(CLEAR_DATABASE_EMPTY_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.database_clean)).assertIsDisplayed()
    }

    private fun show(state: ClearDatabaseUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ClearDatabaseScreen(state = state, onEvent = { event -> events += event }, onBack = {})
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)

    private companion object {
        val SOURCES =
            listOf(
                ClearDatabaseSource(id = 1L, name = "MangaDex", works = 12L, isInstalled = true),
                ClearDatabaseSource(id = 2L, name = "2", works = 1L, isInstalled = false),
            )
    }
}
