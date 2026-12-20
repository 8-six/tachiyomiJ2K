package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.WorkBulkEdit
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.state.LibraryBulkEditForm
import eu.kanade.tachiyomi.feature.library.state.LibraryBulkPick
import eu.kanade.tachiyomi.feature.library.state.LibraryBulkTag
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h720dp-450dpi", fontScale = 0.85f)
class LibraryBulkEditDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<LibraryEvent>()

    private val form =
        LibraryBulkEditForm(
            count = 3,
            initialStatus = 1,
            sharedTags = listOf(LibraryBulkTag("Action"), LibraryBulkTag("Favorites", isCustom = true)),
            sourceTags = listOf(LibraryBulkTag("Action"), LibraryBulkTag("Drama")),
        )

    private val covers =
        LibraryCovers(
            listOf("Blue Period", "Frieren", "Dandadan").map { title ->
                LibraryEntryItem(id = null, key = WorkKey(1L, "/$title"), title = title, kind = MediaKind.MANGA)
            },
        )

    @Test
    fun `a shared status shows picked, a mixed type shows unchanged and the shared tags are chips`() {
        show(form)

        composeRule.onNodeWithText("Edit 3 series").assertExists()
        composeRule.onNodeWithText("Ongoing").assertExists()
        composeRule.onNodeWithText("Unchanged").assertExists()
        composeRule.onNodeWithText("Favorites").assertExists()
        composeRule.onNodeWithText("Changing this will reset the reading mode for these series").assertDoesNotExist()
    }

    @Test
    fun `removing a chip and resetting the tags change the open form`() {
        show(form)

        composeRule.onNodeWithContentDescription("Remove Favorites").performClick()
        composeRule.onNodeWithText("Favorites").assertDoesNotExist()
        composeRule.onNodeWithText("Reset tags").performClick()
        composeRule.onNodeWithText("Drama").assertExists()
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(LibraryEvent.SelectionEdited(WorkBulkEdit(areTagsReset = true)), events.last())
    }

    @Test
    fun `a new series type warns about the reading mode and save sends every change with the typed tag`() {
        show(form)

        composeRule.onNodeWithText("Series type").performClick()
        composeRule.onNodeWithText("Webtoon").performClick()
        composeRule.onNodeWithText("Changing this will reset the reading mode for these series").assertExists()
        composeRule.onNodeWithText("Add tag").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Isekai, Drama")
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(
            LibraryEvent.SelectionEdited(
                WorkBulkEdit(seriesType = SeriesType.WEBTOON, addedTags = listOf("Isekai", "Drama")),
            ),
            events.last(),
        )
    }

    @Test
    fun `done on the tag field adds the tags as chips`() {
        show(form)

        composeRule.onNodeWithText("Add tag").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Isekai")
        composeRule.onNode(hasSetTextAction()).performImeAction()

        composeRule.onNodeWithContentDescription("Remove Isekai").assertExists()
    }

    @Test
    fun libraryBulkEditDialog() {
        show(form)

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryBulkEditDialogDark() {
        show(form.copy(seriesType = LibraryBulkPick.Value(SeriesType.MANHWA)))

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h720dp-450dpi", fontScale = 1.3f)
    fun libraryBulkEditDialogLargeFont() {
        show(form)

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h720dp-450dpi", fontScale = 0.85f)
    fun libraryBulkEditDialogPortuguese() {
        show(form.copy(status = LibraryBulkPick.Source, seriesType = LibraryBulkPick.Value(SeriesType.COMIC)))

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    private fun show(initial: LibraryBulkEditForm) {
        composeRule.setContent {
            var shown by remember { mutableStateOf(initial) }

            TachiTheme(dynamicColor = false) {
                LibraryBulkEditDialog(
                    form = shown,
                    covers = covers,
                    onEvent = { event ->
                        events += event

                        if (event is LibraryEvent.BulkEditChanged) shown = event.form
                    },
                )
            }
        }
    }
}
