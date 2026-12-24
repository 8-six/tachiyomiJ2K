package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_CATEGORY_NAME_TAG
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialogs
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryPage
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class) // A dialog is a window of its own, so the whole screen is captured.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SourceCategoryDialogsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SourceCategoryEvent>()
    private val state =
        SourceCategoryState(
            names = listOf("Fast", "Novels"),
            active = "Fast",
            sources =
                listOf(
                    BrowseSource(id = 1L, name = "Bato", language = "en"),
                    BrowseSource(id = 2L, name = "MangaDex", language = "en"),
                    BrowseSource(id = 3L, name = "Union", language = "pt-BR"),
                ),
        )
    private val editing = SourceCategoryPage.Editing(name = "Fast", memberIds = setOf(2L), isNew = false)

    @Test
    fun `the picker picks a category or none and leads to the manager`() {
        show(SourceCategoryPage.Picker)

        composeRule.onNodeWithText("Novels").performClick()
        composeRule.onNodeWithText("None").performClick()
        composeRule.onNodeWithText("Edit categories").performClick()

        assertEquals(
            listOf(
                SourceCategoryEvent.Picked("Novels"),
                SourceCategoryEvent.Picked(""),
                SourceCategoryEvent.ManagerOpened,
            ),
            events,
        )
    }

    @Test
    fun `the name of a new category is ready to be typed`() {
        show(SourceCategoryPage.Naming)

        composeRule.onNodeWithTag(SOURCE_CATEGORY_NAME_TAG).assertIsFocused()
    }

    @Test
    fun `a taken name cannot be used`() {
        show(SourceCategoryPage.Naming)

        composeRule.onNodeWithTag(SOURCE_CATEGORY_NAME_TAG).performTextInput("Fast")

        composeRule.onNodeWithText("A category with this name already exists").assertIsDisplayed()
        composeRule.onNodeWithText("Create").assertIsNotEnabled()
    }

    @Test
    fun `the editor toggles members, saves and deletes`() {
        show(editing)

        composeRule.onNodeWithText("Bato (EN)").performClick()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(
            listOf(
                SourceCategoryEvent.MemberToggled(1L),
                SourceCategoryEvent.Saved,
                SourceCategoryEvent.DeleteClicked,
            ),
            events,
        )
    }

    @Test
    fun `the manager opens a category and deleting asks first`() {
        show(SourceCategoryPage.Manager)

        composeRule.onNodeWithText("Novels").performClick()

        assertEquals(listOf(SourceCategoryEvent.EditClicked("Novels")), events)
    }

    @Test
    fun categoryPickerLight() {
        show(SourceCategoryPage.Picker)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun categoryPickerDark() {
        show(SourceCategoryPage.Picker, darkTheme = true)
        captureScreenRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun categoryMembersLargeFont() {
        show(editing)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun categoryMembersPortuguese() {
        show(editing)
        captureScreenRoboImage()
    }

    private fun show(
        page: SourceCategoryPage,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                SourceCategoryDialogs(state = state.copy(page = page), onEvent = { event -> events += event })
            }
        }
    }
}
