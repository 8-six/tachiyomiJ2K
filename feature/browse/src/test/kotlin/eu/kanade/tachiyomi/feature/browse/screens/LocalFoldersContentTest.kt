package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.browse.local.LocalFolderStatus
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderRow
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersEvent
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersNotice
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LocalFoldersContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `rows show the path, the volume and a lost grant`() {
        show(LOADED)

        composeRule.onNodeWithText("Manga").assertIsDisplayed()
        composeRule.onNodeWithText("Internal storage").assertIsDisplayed()
        composeRule.onNodeWithText("Books").assertIsDisplayed()
        composeRule.onNodeWithText("Access lost. Add the folder again to read it.").assertIsDisplayed()
    }

    @Test
    fun `remove sends the folder and add opens the picker`() {
        val events = mutableListOf<LocalFoldersEvent>()
        var adds = 0

        show(LOADED, onEvent = { events += it }, onAddClick = { adds++ })
        composeRule.onNodeWithContentDescription("Remove Books").performClick()
        composeRule.onNodeWithTag(LOCAL_FOLDERS_ADD_TAG).performClick()

        assertEquals(listOf<LocalFoldersEvent>(LocalFoldersEvent.FolderRemoved(BOOKS)), events)
        assertEquals(1, adds)
    }

    @Test
    fun `no folders explains what a folder holds`() {
        show(LocalFoldersUiState(isLoading = false))

        composeRule.onNodeWithText("No folders added").assertIsDisplayed()
    }

    @Test
    fun `a refused grant shows a snackbar and clears the notice`() {
        val events = mutableListOf<LocalFoldersEvent>()

        show(LOADED.copy(notice = LocalFoldersNotice.ADD_FAILED), onEvent = { events += it })

        composeRule.onNodeWithText("The folder could not be kept. Pick it again.").assertIsDisplayed()
        assertEquals(listOf<LocalFoldersEvent>(LocalFoldersEvent.NoticeShown), events)
    }

    private fun show(
        state: LocalFoldersUiState,
        onEvent: (LocalFoldersEvent) -> Unit = {},
        onAddClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LocalFoldersContent(state = state, onEvent = onEvent, onAddClick = onAddClick, onBack = {})
            }
        }
    }

    internal companion object {
        const val MANGA = "content://com.android.externalstorage.documents/tree/primary%3AManga"
        const val BOOKS = "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3ABooks"

        val LOADED =
            LocalFoldersUiState(
                isLoading = false,
                folders =
                    listOf(
                        LocalFolderRow(
                            uri = MANGA,
                            label = SafTreeLabel(volumeId = "primary", path = "Manga"),
                            status = LocalFolderStatus.OK,
                        ),
                        LocalFolderRow(
                            uri = BOOKS,
                            label = SafTreeLabel(volumeId = "1A2B-3C4D", path = "Books"),
                            status = LocalFolderStatus.ACCESS_LOST,
                        ),
                    ),
            )
    }
}
