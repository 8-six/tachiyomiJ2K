package eu.kanade.tachiyomi.ui.updater

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import eu.kanade.tachiyomi.core.ui.R as UiR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class AppUpdateDialogContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<AppUpdateEvent>()

    @Test
    fun `an update shows its version and notes and offers download and skip`() {
        show(state())

        composeRule.onNodeWithText(localized(R.string.app_update_available)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.app_update_version, "v1.3.0")).assertIsDisplayed()
        composeRule.onNodeWithText("\u2022 Faster library").assertIsDisplayed()
        composeRule.onNodeWithText(localized(UiR.string.ui_download)).assertHasClickAction().performClick()
        composeRule.onNodeWithText(localized(R.string.app_update_skip)).assertHasClickAction().performClick()

        assertEquals(listOf(AppUpdateEvent.DownloadClicked, AppUpdateEvent.SkipClicked), events)
    }

    @Test
    fun `the notes' Markdown is drawn, not shown as written`() {
        show(state().copy(notes = "### Changes since your build\n\n- **Faster** library"))

        composeRule.onNodeWithText("Changes since your build", substring = true).assertExists()
        composeRule.onNodeWithText("\u2022 Faster library", substring = true).assertExists()
        composeRule.onNodeWithText("###", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a running download shows its progress and only cancel`() {
        show(state(download = AppDownloadState.Running(percent = 40)))

        composeRule.onNodeWithText(localized(R.string.app_update_downloading_percent, 40)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.app_update_skip)).assertDoesNotExist()
        composeRule.onNodeWithText(localized(UiR.string.ui_cancel)).performClick()

        assertEquals(listOf(AppUpdateEvent.CancelClicked), events)
    }

    @Test
    fun `a downloaded update offers install`() {
        show(state(download = AppDownloadState.Ready(File("update.apk"))))

        composeRule.onNodeWithText(localized(R.string.app_update_install)).performClick()

        assertEquals(listOf(AppUpdateEvent.InstallClicked), events)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `a nightly in brazilian portuguese reads localized resources`() {
        show(state(isNightly = true, download = AppDownloadState.Failed))

        composeRule.onNodeWithText(localized(R.string.app_update_available_nightly)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(R.string.app_update_download_error)).assertIsDisplayed()
        composeRule.onNodeWithText(localized(UiR.string.ui_download)).performClick()

        assertEquals("Baixar", localized(UiR.string.ui_download))
        assertEquals(listOf(AppUpdateEvent.DownloadClicked), events)
    }

    private fun state(
        isNightly: Boolean = false,
        download: AppDownloadState = AppDownloadState.Idle,
    ) = AppUpdateDialogState(
        version = "v1.3.0",
        notes = "- Faster library",
        isNightly = isNightly,
        isBeta = false,
        download = download,
    )

    private fun show(state: AppUpdateDialogState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                AppUpdateDialogContent(state = state, onEvent = { events += it })
            }
        }
    }

    private fun localized(
        @StringRes id: Int,
        vararg args: Any,
    ): String = RuntimeEnvironment.getApplication().getString(id, *args)
}
