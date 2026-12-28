package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.DebugInfoUiState
import org.junit.Assert.assertEquals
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
class DebugInfoScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the page opens worker info and goes back`() {
        var workerInfo = 0
        var backs = 0

        show(state = DebugInfoUiState(info = DEBUG_INFO), onWorkerInfo = { workerInfo += 1 }, onBack = { backs += 1 })

        composeRule
            .onNodeWithText(string(R.string.worker_info))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithContentDescription(string(UiR.string.ui_back)).performClick()

        assertEquals(1, workerInfo)
        assertEquals(1, backs)
    }

    @Test
    fun `the page opens the backup file's schema`() {
        var opened = 0

        show(state = DebugInfoUiState(info = DEBUG_INFO), onBackupSchema = { opened += 1 })

        composeRule
            .onNodeWithText(string(R.string.debug_backup_schema))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `the app and device facts show under J2K's headers`() {
        show(state = DebugInfoUiState(info = DEBUG_INFO))

        composeRule.onNodeWithText(string(R.string.debug_app_info)).assertIsDisplayed()
        composeRule.onNodeWithText("0.1.0 (release)").assertIsDisplayed()
        composeRule.onNodeWithText("f39045600").assertIsDisplayed()
        composeRule.onNodeWithText("arm64-v8a, armeabi-v7a").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("3.15 MB").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.debug_device_info)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(DEBUG_INFO.model).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(DEBUG_INFO.androidVersion).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the one ui version shows only on a samsung device`() {
        show(state = DebugInfoUiState(info = DEBUG_INFO.copy(oneUiVersion = "6.1")))

        composeRule.onNodeWithText(string(R.string.debug_one_ui_version)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("6.1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.debug_miui_version)).assertDoesNotExist()
    }

    @Test
    fun `the miui version shows only on a miui device`() {
        show(state = DebugInfoUiState(info = DEBUG_INFO.copy(miuiVersion = "14")))

        composeRule.onNodeWithText(string(R.string.debug_miui_version)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("14").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.debug_one_ui_version)).assertDoesNotExist()
    }

    @Test
    fun `missing facts read as unknown and a local build hides commit and build time`() {
        val info = DEBUG_INFO.copy(commitSha = "", buildTime = null, webView = null, databaseBytes = null)

        show(state = DebugInfoUiState(info = info))

        composeRule.onNodeWithText(string(R.string.debug_commit)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.debug_build_time)).assertDoesNotExist()
        composeRule.onAllNodesWithText(string(R.string.debug_unknown)).assertCountEquals(2)
    }

    private fun show(
        state: DebugInfoUiState,
        onWorkerInfo: () -> Unit = {},
        onBackupSchema: () -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DebugInfoScreen(
                    state = state,
                    onWorkerInfo = onWorkerInfo,
                    onBackupSchema = onBackupSchema,
                    onBack = onBack,
                )
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
