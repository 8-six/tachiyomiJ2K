package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryPick
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryPicks
import eu.kanade.tachiyomi.feature.library.state.categoryChange
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class LibraryCategoryPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading = CategoryKey(MediaKind.MANGA, "Reading")
    private val created = mutableListOf<CategoryKey>()
    private var added: Set<CategoryKey> = emptySet()

    @Test
    fun `without categories a new one is made, ticked and moved to, as in J2K`() {
        show(LibraryCategoryPicks(kinds = listOf(MediaKind.MANGA)))
        composeRule.onNodeWithText("Move").assertIsNotEnabled()

        composeRule.onNodeWithText("New category").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Reading")
        composeRule.onNodeWithText("Create").performClick()

        composeRule.onNodeWithText("Reading").assertIsOn()
        composeRule.onNodeWithText("Move").performClick()

        assertEquals(listOf(reading), created)
        assertEquals(setOf(reading), added)
    }

    @Test
    fun `a taken name is refused`() {
        show(
            LibraryCategoryPicks(
                items = listOf(LibraryCategoryPick(reading, ToggleableState.Off)),
                kinds = listOf(MediaKind.MANGA),
            ),
        )

        composeRule.onNodeWithText("New category").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("reading")

        composeRule.onNodeWithText("Create").assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h720dp-night-xhdpi", fontScale = 1.3f)
    fun categoryPickerEmptyPtBrDark() {
        show(LibraryCategoryPicks(kinds = listOf(MediaKind.MANGA)), darkTheme = true)

        composeRule.onAllNodes(isDialog()).onFirst().captureRoboImage()
    }

    @Test
    fun categoryPickerTree() {
        val items =
            listOf("Reading" to 0, "Weekly" to 1, "Daily" to 2, "Later" to 0).map { (name, depth) ->
                LibraryCategoryPick(CategoryKey(MediaKind.MANGA, name), ToggleableState.Off, depth = depth)
            }

        show(LibraryCategoryPicks(items = items, kinds = listOf(MediaKind.MANGA)))

        composeRule.onAllNodes(isDialog()).onFirst().captureRoboImage()
    }

    private fun show(
        picks: LibraryCategoryPicks,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                LibraryCategoryPickerDialog(
                    picks = picks,
                    onConfirm = { states, initial -> added = categoryChange(initial, states).added },
                    onDismiss = {},
                    onCreate = { key -> created += key },
                )
            }
        }
    }
}
