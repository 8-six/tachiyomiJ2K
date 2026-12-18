package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.backup.BackupRestoreCheck
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupAction
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsRestoreCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import android.R as AndroidR

@RunWith(RobolectricTestRunner::class)
class SettingsRestoreDialogsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val actions = mutableListOf<SettingsBackupAction>()

    @Test
    fun `the restore dialog lists missing sources and trackers and restores on confirm`() {
        val check = BackupRestoreCheck(missingSources = listOf("MangaDex"), missingTrackers = listOf("AniList"))
        val backup = SettingsBackupUiState(restoreUri = "content://backup.tachibk", restoreCheck = check)

        composeRule.setContent { TachiTheme { SettingsRestoreDialog(backup = backup, onAction = actions::add) } }

        composeRule.onNodeWithText(string(R.string.restore_missing_sources)).assertIsDisplayed()
        composeRule.onNodeWithText("- MangaDex").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.restore_missing_trackers)).assertIsDisplayed()
        composeRule.onNodeWithText("- AniList").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.restore)).performClick()

        assertEquals(listOf<SettingsBackupAction>(SettingsBackupAction.RestoreConfirmed), actions)
    }

    @Test
    fun `nothing missing shows no missing lists and cancel dismisses`() {
        val backup = SettingsBackupUiState(restoreUri = "content://backup.tachibk")

        composeRule.setContent { TachiTheme { SettingsRestoreDialog(backup = backup, onAction = actions::add) } }

        composeRule.onNodeWithText(string(R.string.restore_missing_sources)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.restore_missing_trackers)).assertDoesNotExist()
        composeRule.onNodeWithText(string(AndroidR.string.cancel)).performClick()

        assertEquals(listOf<SettingsBackupAction>(SettingsBackupAction.DialogDismissed), actions)
    }

    @Test
    fun `a backup with no entries is refused as j2k does`() {
        var isDismissed = false

        composeRule.setContent {
            TachiTheme {
                SettingsInvalidBackupDialog(rejected = SettingsRestoreCheck.Empty, onDismiss = { isDismissed = true })
            }
        }

        composeRule.onNodeWithText(string(R.string.invalid_backup_file)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.backup_has_no_manga)).assertIsDisplayed()
        composeRule.onNodeWithText(string(AndroidR.string.cancel)).performClick()

        assertTrue(isDismissed)
    }

    private fun string(id: Int): String = RuntimeEnvironment.getApplication().getString(id)
}
