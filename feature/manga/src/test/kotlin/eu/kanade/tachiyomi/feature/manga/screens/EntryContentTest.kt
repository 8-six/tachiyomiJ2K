package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class EntryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val loaded =
        EntryUiState(
            isLoading = false,
            title = "Blue Period",
            kind = MediaKind.MANGA,
            chapters =
                listOf(
                    EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0),
                    EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 4),
                    EntryChapterRow(path = "/1", title = "Chapter 1", isRead = true, position = 0),
                ),
        )

    @Test
    fun chaptersShowReadStateAndSavedPage() {
        show(loaded)

        composeRule.onNodeWithText("Chapter 3").assertExists()
        composeRule.onNodeWithText("Page 5").assertExists()
        composeRule.onNodeWithText("Read").assertExists()
    }

    @Test
    fun clickingAChapterReportsItsPath() {
        val clicked = mutableListOf<String>()

        show(loaded, onChapterClick = { clicked += it })
        composeRule.onNodeWithText("Chapter 2").performClick()

        assertEquals(listOf("/2"), clicked)
    }

    @Test
    fun migrateActionReportsClick() {
        var clicks = 0

        show(loaded, onMigrate = { clicks += 1 })
        composeRule.onNodeWithText("Migrate").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun missingEntryShowsItsMessage() {
        show(EntryUiState(isLoading = false, isMissing = true))

        composeRule.onNodeWithText("This entry is no longer in the library.").assertIsDisplayed()
    }

    @Test
    fun entryContentLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun entryContentDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryEmpty() {
        show(EntryUiState(isLoading = false, title = "Blue Period"))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryMissing() {
        show(EntryUiState(isLoading = false, isMissing = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryLoading() {
        show(EntryUiState())
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: EntryUiState,
        darkTheme: Boolean = false,
        onChapterClick: (String) -> Unit = {},
        onMigrate: () -> Unit = {},
        onEditEvent: (EntryEditEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                EntryContent(
                    state = state,
                    onChapterClick = onChapterClick,
                    onMigrate = onMigrate,
                    onEditEvent = onEditEvent,
                )
            }
        }
    }
}
