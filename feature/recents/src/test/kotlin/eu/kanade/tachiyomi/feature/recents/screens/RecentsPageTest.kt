package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_MORE_TAG
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter
import eu.kanade.tachiyomi.feature.recents.state.RecentsPageEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsPageState
import eu.kanade.tachiyomi.feature.recents.state.UpdatesLibraryNotice
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val APP_ITEM_TAG = "app_overflow_item"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class RecentsPageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<Pair<RecentsViewTab, RecentsPageEvent>>()
    private var tab by mutableStateOf(RecentsViewTab.GROUPED)
    private var state by mutableStateOf(loaded)
    private var settingsClicks = 0
    private var downloadsClicks = 0

    private val items: @Composable (onDismiss: () -> Unit) -> Unit = { onDismiss ->
        DropdownMenuItem(
            text = { Text("Settings") },
            onClick = {
                onDismiss()
                settingsClicks++
            },
            modifier = Modifier.testTag(APP_ITEM_TAG),
        )
    }

    @Test
    fun `every mode has the same buttons`() {
        show(items)

        RecentsViewTab.entries.forEach { mode ->
            tab = mode

            composeRule.onNodeWithContentDescription("Download queue").assertExists()
            composeRule.onNodeWithContentDescription("Display options").assertExists()
            composeRule.onNodeWithTag(RECENTS_MORE_TAG).assertExists()
        }

        composeRule.onNodeWithContentDescription("Download queue").performClick()
        assertEquals(1, downloadsClicks)
    }

    @Test
    fun `the overflow updates the library and opens the app's entries`() {
        show(items)

        composeRule.onNodeWithTag(APP_ITEM_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(RECENTS_MORE_TAG).performClick()
        composeRule.onNodeWithText("Update library").performClick()
        composeRule.onNodeWithTag(APP_ITEM_TAG).assertDoesNotExist()
        assertEquals(listOf(RecentsViewTab.GROUPED to RecentsPageEvent.LibraryUpdateRequested), events)

        composeRule.onNodeWithTag(RECENTS_MORE_TAG).performClick()
        composeRule.onNodeWithTag(APP_ITEM_TAG).performClick()
        composeRule.onNodeWithTag(APP_ITEM_TAG).assertDoesNotExist()
        assertEquals(1, settingsClicks)
    }

    @Test
    fun `without the app's items the top bar shows no overflow button`() {
        show(overflow = null)

        composeRule.onNodeWithTag(RECENTS_MORE_TAG).assertDoesNotExist()
    }

    @Test
    fun `the next mode gets the search text`() {
        show(items)
        composeRule.onNode(hasSetTextAction()).performTextInput("blue")
        composeRule.waitForIdle()
        events.clear()

        tab = RecentsViewTab.HISTORY
        composeRule.waitForIdle()

        composeRule.onNodeWithText("blue").assertExists()
        assertEquals(listOf(RecentsViewTab.HISTORY to RecentsPageEvent.QueryChanged("blue")), events)
    }

    @Test
    fun `the update snackbar outlives a change of mode and cancels where it began`() {
        show(items)
        state = loaded.copy(libraryUpdateNotice = UpdatesLibraryNotice.STARTED)
        composeRule.waitForIdle()

        tab = RecentsViewTab.HISTORY
        state = loaded
        composeRule.onNodeWithText("History").assertIsSelected()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                RecentsViewTab.GROUPED to RecentsPageEvent.LibraryUpdateNoticeShown,
                RecentsViewTab.GROUPED to RecentsPageEvent.LibraryUpdateCancelled,
            ),
            events,
        )
    }

    private fun show(overflow: (@Composable (onDismiss: () -> Unit) -> Unit)?) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                val mode = tab

                RecentsPage(
                    tab = mode,
                    state = state,
                    onEvent = { event -> events += mode to event },
                    onTabSelect = {},
                    onDownloadsClick = { downloadsClicks++ },
                    onOptionsClick = {},
                    overflowItems = overflow,
                ) {}
            }
        }
    }

    private companion object {
        val loaded =
            RecentsPageState(
                isLoading = false,
                hasError = false,
                query = "",
                kindFilter = RecentsKindFilter.ALL,
                hasNovels = false,
                libraryUpdateNotice = null,
            )
    }
}
