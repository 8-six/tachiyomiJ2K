package eu.kanade.tachiyomi.feature.settings.screens

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupAction
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsExportStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h1000dp-450dpi", fontScale = 0.85f)
class SettingsBackupContentTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<SettingsBackupAction>()

    @Test
    fun `export database opens the file creator with j2k's file name`() {
        show()

        composeRule.onNodeWithText(string(R.string.export_database_summary)).assertExists()
        composeRule
            .onNodeWithText(string(R.string.export_database))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        val intent = shadowOf(composeRule.activity).nextStartedActivityForResult.intent

        assertEquals(listOf(SettingsBackupAction.ExportRequested), actions)
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
        assertEquals(DATABASE_FILE, intent.getStringExtra(Intent.EXTRA_TITLE))
    }

    @Test
    fun `export database opens nothing while an export runs`() {
        show(SettingsBackupUiState(export = SettingsExportStatus.Exporting))

        composeRule.onNodeWithText(string(R.string.export_database)).performClick()

        assertEquals(listOf(SettingsBackupAction.ExportRequested), actions)
        assertNull(shadowOf(composeRule.activity).nextStartedActivityForResult)
    }

    @Test
    fun `a finished export shows its message and clears the result`() {
        show(SettingsBackupUiState(export = SettingsExportStatus.Exported))

        composeRule.waitUntil { SettingsBackupAction.ExportResultShown in actions }
        composeRule.onNodeWithText(string(R.string.database_exported)).assertExists()
    }

    @Test
    fun `a failed export shows the error's words`() {
        show(SettingsBackupUiState(export = SettingsExportStatus.Failed("disk full")))

        composeRule.waitUntil { SettingsBackupAction.ExportResultShown in actions }
        composeRule.onNodeWithText(string(R.string.database_export_failed, "disk full")).assertExists()
    }

    private fun show(backup: SettingsBackupUiState = SettingsBackupUiState()) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsBackupContent(
                    state = SettingsUiState(),
                    backup = backup,
                    onEvent = {},
                    onAction = { action -> actions += action },
                    onBack = {},
                    databaseFileName = { DATABASE_FILE },
                )
            }
        }
    }

    private fun string(
        @StringRes id: Int,
        vararg args: Any,
    ): String = composeRule.activity.getString(id, *args)

    private companion object {
        const val DATABASE_FILE = "tachiyomi_2026-12-18_10-30.db"
    }
}
