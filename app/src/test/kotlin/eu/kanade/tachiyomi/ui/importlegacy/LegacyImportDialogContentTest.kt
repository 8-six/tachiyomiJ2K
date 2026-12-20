package eu.kanade.tachiyomi.ui.importlegacy

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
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
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LegacyImportDialogContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `available shows counts and actions and reports both clicks`() {
        val events = mutableListOf<LegacyImportEvent>()

        show(state = LegacyImportUiState.Available(works = 3, categories = 2), onEvent = { events += it })
        composeRule.onNodeWithText(localized(R.string.legacy_import_title)).assertIsDisplayed()
        composeRule
            .onNodeWithText(localized(R.string.legacy_import_body, works(3), categories(2)))
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(localized(R.string.legacy_import_action_import))
            .assertHasClickAction()
            .performClick()
        composeRule
            .onNodeWithText(localized(R.string.legacy_import_action_not_now))
            .assertHasClickAction()
            .performClick()

        assertEquals(
            listOf<LegacyImportEvent>(LegacyImportEvent.ImportClicked, LegacyImportEvent.NotNowClicked),
            events,
        )
    }

    @Test
    fun `available in english uses singular forms`() {
        show(state = LegacyImportUiState.Available(works = 1, categories = 1))

        composeRule
            .onNodeWithText(localized(R.string.legacy_import_body, works(1), categories(1)))
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `available in brazilian portuguese reads localized resources and reports both clicks`() {
        val events = mutableListOf<LegacyImportEvent>()

        show(state = LegacyImportUiState.Available(works = 3, categories = 2), onEvent = { events += it })
        composeRule.onNodeWithText(localized(R.string.legacy_import_title)).assertIsDisplayed()
        composeRule
            .onNodeWithText(localized(R.string.legacy_import_body, works(3), categories(2)))
            .assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_import)).performClick()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_not_now)).performClick()

        assertEquals(
            listOf<LegacyImportEvent>(LegacyImportEvent.ImportClicked, LegacyImportEvent.NotNowClicked),
            events,
        )
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `available in brazilian portuguese uses singular forms`() {
        show(state = LegacyImportUiState.Available(works = 1, categories = 1))

        composeRule
            .onNodeWithText(localized(R.string.legacy_import_body, works(1), categories(1)))
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `available in brazilian portuguese at font scale two keeps actions accessible`() {
        val events = mutableListOf<LegacyImportEvent>()

        // The dialog has its own window, which reads the system font scale and ignores LocalDensity.
        RuntimeEnvironment.setFontScale(2f)
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                LegacyImportDialogContent(
                    state = LegacyImportUiState.Available(works = 3, categories = 2),
                    onEvent = { events += it },
                )
            }
        }

        composeRule.onNodeWithText(localized(R.string.legacy_import_title)).assertIsDisplayed()
        composeRule
            .onNodeWithText(localized(R.string.legacy_import_body, works(3), categories(2)))
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(localized(R.string.legacy_import_action_import))
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        composeRule
            .onNodeWithText(localized(R.string.legacy_import_action_not_now))
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()

        assertEquals(
            listOf<LegacyImportEvent>(LegacyImportEvent.ImportClicked, LegacyImportEvent.NotNowClicked),
            events,
        )
    }

    @Test
    fun `checking shows indeterminate progress without actions`() {
        show(state = LegacyImportUiState.Checking)

        composeRule.onNodeWithText(localized(R.string.legacy_import_title)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.legacy_import_checking)).assertIsDisplayed()
        composeRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
        assertNoActions()
    }

    @Test
    fun `importing shows indeterminate progress without actions`() {
        show(state = LegacyImportUiState.Importing)

        composeRule.onNodeWithText(localized(R.string.legacy_import_title)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.legacy_import_importing)).assertIsDisplayed()
        composeRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
        assertNoActions()
    }

    @Test
    fun `done shows the imported counts and reports close`() {
        val events = mutableListOf<LegacyImportEvent>()

        show(
            state = LegacyImportUiState.Done(report = legacyImportReport(works = 3, chapters = 7, ignored = 2)),
            onEvent = { events += it },
        )
        val expected = localized(R.string.legacy_import_done, works(3), chapters(7), ignored(2))

        composeRule.onNodeWithText(expected).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_close)).performClick()

        assertEquals(listOf<LegacyImportEvent>(LegacyImportEvent.CloseClicked), events)
    }

    @Test
    fun `done in english uses singular forms`() {
        show(
            state = LegacyImportUiState.Done(report = legacyImportReport(works = 1, chapters = 1, ignored = 1)),
        )

        val expected = localized(R.string.legacy_import_done, works(1), chapters(1), ignored(1))

        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `done in brazilian portuguese uses plural forms`() {
        show(
            state = LegacyImportUiState.Done(report = legacyImportReport(works = 3, chapters = 7, ignored = 2)),
        )

        val expected = localized(R.string.legacy_import_done, works(3), chapters(7), ignored(2))

        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `done in brazilian portuguese uses singular forms`() {
        show(
            state = LegacyImportUiState.Done(report = legacyImportReport(works = 1, chapters = 1, ignored = 1)),
        )

        val expected = localized(R.string.legacy_import_done, works(1), chapters(1), ignored(1))

        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun `failed shows every localized error reason without leaking details and reports close`() {
        val events = mutableListOf<LegacyImportEvent>()
        var state by mutableStateOf<LegacyImportUiState>(LegacyImportUiState.Failed(LegacyImportError.Locked))

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                LegacyImportDialogContent(state = state, onEvent = { events += it })
            }
        }

        val errors =
            listOf(
                LegacyImportError.Locked to localized(R.string.legacy_import_error_locked),
                LegacyImportError.Corrupt to localized(R.string.legacy_import_error_corrupt),
                LegacyImportError.UnsupportedVersion(version = 31) to
                    localized(R.string.legacy_import_error_unsupported_version, 31),
                LegacyImportError.MissingSchema(missing = listOf("secret_table")) to
                    localized(R.string.legacy_import_error_missing_schema),
                LegacyImportError.Io(reason = "/secret/path") to localized(R.string.legacy_import_error_io),
                LegacyImportError.InvalidData(reason = "secret value") to
                    localized(R.string.legacy_import_error_invalid_data),
            )

        for ((error, reason) in errors) {
            state = LegacyImportUiState.Failed(error = error)
            composeRule.waitForIdle()
            composeRule
                .onNodeWithText(localized(R.string.legacy_import_failed, reason))
                .assertIsDisplayed()
            composeRule.onNodeWithText("secret", substring = true).assertDoesNotExist()
        }

        composeRule.onNodeWithText(localized(R.string.legacy_import_action_close)).performClick()

        assertEquals(listOf<LegacyImportEvent>(LegacyImportEvent.CloseClicked), events)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `failed in brazilian portuguese shows the localized reason and reports close`() {
        val events = mutableListOf<LegacyImportEvent>()

        show(
            state = LegacyImportUiState.Failed(error = LegacyImportError.UnsupportedVersion(version = 31)),
            onEvent = { events += it },
        )
        val reason = localized(R.string.legacy_import_error_unsupported_version, 31)
        val expected = localized(R.string.legacy_import_failed, reason)

        composeRule.onNodeWithText(expected).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_close)).performClick()

        assertEquals(listOf<LegacyImportEvent>(LegacyImportEvent.CloseClicked), events)
    }

    @Test
    fun `not found shows the message and reports close`() {
        val events = mutableListOf<LegacyImportEvent>()

        show(state = LegacyImportUiState.NotFound, onEvent = { events += it })
        composeRule.onNodeWithText(localized(R.string.legacy_import_not_found)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_import)).assertDoesNotExist()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_not_now)).assertDoesNotExist()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_close)).performClick()

        assertEquals(listOf<LegacyImportEvent>(LegacyImportEvent.CloseClicked), events)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `not found in brazilian portuguese reads the localized message`() {
        show(state = LegacyImportUiState.NotFound)

        composeRule.onNodeWithText(localized(R.string.legacy_import_not_found)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_close)).assertIsDisplayed()
    }

    @Test
    fun `dismissed renders no dialog`() {
        show(state = LegacyImportUiState.Dismissed)

        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.onNodeWithText(localized(R.string.legacy_import_title)).assertDoesNotExist()
    }

    private fun assertNoActions() {
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_import)).assertDoesNotExist()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_not_now)).assertDoesNotExist()
        composeRule.onNodeWithText(localized(R.string.legacy_import_action_close)).assertDoesNotExist()
    }

    private fun show(
        state: LegacyImportUiState,
        onEvent: (LegacyImportEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                LegacyImportDialogContent(state = state, onEvent = onEvent)
            }
        }
    }

    private fun works(count: Int): String = plural(id = R.plurals.legacy_import_works, count = count)

    private fun categories(count: Int): String = plural(id = R.plurals.legacy_import_categories, count = count)

    private fun chapters(count: Int): String = plural(id = R.plurals.legacy_import_chapters, count = count)

    private fun ignored(count: Int): String = plural(id = R.plurals.legacy_import_ignored, count = count)

    private fun plural(
        @PluralsRes id: Int,
        count: Int,
    ): String = RuntimeEnvironment.getApplication().resources.getQuantityString(id, count, count)

    private fun localized(
        @StringRes id: Int,
        vararg args: Any,
    ): String = RuntimeEnvironment.getApplication().resources.getString(id, *args)
}
