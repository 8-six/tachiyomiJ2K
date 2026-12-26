package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.downloads.components.STORAGE_CHANGE_FOLDER_TAG
import eu.kanade.tachiyomi.feature.downloads.state.DownloadFolderSize
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageUiState
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsFolder
import eu.kanade.tachiyomi.feature.downloads.state.withUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class DownloadStorageContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<DownloadStorageEvent>()
    private var isPickerOpened = false
    private var isRestarted = false
    private val loaded = DownloadStorageUiState().withUsage(STORAGE_FOLDERS)

    @Test
    fun `the folder, total and each work folder are listed`() {
        show(loaded)

        composeRule.onNodeWithText("App storage (internal)").assertIsDisplayed()
        composeRule.onNodeWithText("One Piece").assertIsDisplayed()
        composeRule.onNodeWithText("Naruto").assertIsDisplayed()
    }

    @Test
    fun `tapping a row toggles it`() {
        show(loaded)
        composeRule.onNodeWithText("Naruto").performClick()

        assertEquals(DownloadStorageEvent.FolderToggled("Bato/Naruto"), events.single())
    }

    @Test
    fun `a selection shows the delete button and its dialog confirms`() {
        show(loaded.copy(selected = setOf("Bato/Naruto"), isConfirmingDelete = true))

        composeRule.onNodeWithText("Delete downloads?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(DownloadStorageEvent.DeleteConfirmed, events.single())
    }

    @Test
    fun `the delete button asks first`() {
        show(loaded.copy(selected = setOf("Bato/Naruto")))
        composeRule.onNodeWithTag(STORAGE_DELETE_TAG).performClick()

        assertEquals(DownloadStorageEvent.DeleteClicked, events.single())
    }

    @Test
    fun `selected rows show checked`() {
        show(loaded.copy(selected = setOf("Bato/Naruto")))

        composeRule.onNodeWithText("Naruto").assertIsOn()
    }

    @Test
    fun `change folder opens the picker and a new folder asks for a restart`() {
        show(loaded.copy(folder = DownloadsFolder(path = "Download/Tachi", isRestartNeeded = true)))
        composeRule.onNodeWithTag(STORAGE_CHANGE_FOLDER_TAG).performClick()

        assertTrue(isPickerOpened)
        composeRule.onNodeWithText("Download/Tachi").assertIsDisplayed()
        composeRule.onNodeWithText("Restart the app to save new downloads in this folder").assertIsDisplayed()

        composeRule.onNodeWithText("Restart now").performClick()
        assertTrue(isRestarted)
    }

    @Test
    fun `an empty folder says no downloads were found`() {
        show(DownloadStorageUiState(isLoading = false))

        composeRule.onNodeWithText("Download folder").assertIsDisplayed()
        composeRule.onNodeWithText("No downloads found").assertIsDisplayed()
        composeRule.onNodeWithText("Downloaded chapters show here", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-420dpi", fontScale = 1.3f)
    fun `an empty folder keeps the card and its message reachable in landscape`() {
        show(DownloadStorageUiState(isLoading = false))

        composeRule.onNodeWithText("Download folder").assertIsDisplayed()
        composeRule.onNodeWithTag(STORAGE_LIST_TAG).performScrollToNode(hasText("No downloads found"))
        composeRule.onNodeWithText("No downloads found").assertIsDisplayed()
        composeRule.onNodeWithText("Downloaded chapters show here", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-420dpi", fontScale = 1.3f)
    fun `a full folder list keeps the last folder reachable in landscape`() {
        val folders =
            STORAGE_FOLDERS +
                List(8) { index ->
                    DownloadFolderSize(
                        id = "Source/Work $index",
                        sourceName = "Source",
                        workName = "Work $index",
                        bytes = 1024L,
                    )
                }

        show(DownloadStorageUiState().withUsage(folders))

        composeRule.onNodeWithTag(STORAGE_LIST_TAG).performScrollToNode(hasText("Work 7"))
        composeRule.onNodeWithText("Work 7").assertIsDisplayed()
    }

    @Test
    fun `a folder that cannot be reached is not called empty`() {
        show(DownloadStorageUiState(isLoading = false, isFolderMissing = true))

        composeRule.onNodeWithText("This folder can't be reached", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("No downloads found").assertDoesNotExist()
    }

    private fun show(state: DownloadStorageUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DownloadStorageContent(
                    state = state,
                    onEvent = events::add,
                    onBack = {},
                    onChangeFolder = { isPickerOpened = true },
                    onRestart = { isRestarted = true },
                )
            }
        }
    }
}

internal val STORAGE_FOLDERS =
    listOf(
        DownloadFolderSize(
            id = "MangaDex/One Piece",
            sourceName = "MangaDex",
            workName = "One Piece",
            bytes = 734_003_200L,
        ),
        DownloadFolderSize(id = "Bato/Naruto", sourceName = "Bato", workName = "Naruto", bytes = 52_428_800L),
    )
