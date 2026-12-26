package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTocEntry
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChapterItem
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChaptersPanel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Chapter titles in the contents: headings for numbered or path names, and a number for nameless chapters. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class NovelContentsPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val picked = mutableListOf<String>()
    private val bookmarks = mutableListOf<Pair<String, Int?>>()
    private val contents =
        listOf(
            NovelTocEntry(chapterPath = "/b#cover.xhtml", title = "Cover"),
            NovelTocEntry(chapterPath = "/b#s1.xhtml", title = "Section 1", heading = "The Gate"),
            NovelTocEntry(chapterPath = "/b#s2.xhtml", title = "OEBPS/Text/s2.xhtml", heading = "The Road"),
            NovelTocEntry(chapterPath = "/b#s3.xhtml", title = "s3.xhtml"),
            NovelTocEntry(chapterPath = "/b#s4.xhtml", title = "Chapter 5", heading = "Chapter 5: The City"),
        )

    @Test
    fun numberedAndPathNamesShowTheChapterHeading() {
        show()
        composeRule.onNodeWithText("Section 1").assertExists()
        composeRule.onNodeWithText("The Gate", substring = true).assertExists()
        composeRule.onNodeWithText("The Road").assertExists()
        composeRule.onNodeWithText("OEBPS/Text/s2.xhtml").assertDoesNotExist()
        composeRule.onNodeWithText("Chapter 5: The City").assertExists()
        composeRule.onNodeWithText("Chapter 5").assertDoesNotExist()
        composeRule.onNodeWithText("Chapter 4").performClick()

        assertEquals(listOf("/b#s3.xhtml"), picked)
    }

    @Test
    fun aFileNameThatRepeatsTheHeadingIsSaidOnce() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ReaderChaptersPanel(
                    chapters =
                        listOf(
                            ReaderChapterItem(
                                path = "/1",
                                title = "Section 1",
                                heading = "Chapter 1",
                                scanlator = "Chapter 1",
                            ),
                        ),
                    currentPath = "/1",
                    onPick = {},
                    onBookmark = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Chapter 1").assertExists()
    }

    @Test
    fun aRowTogglesItsOwnBookmark() {
        show()
        composeRule.onAllNodesWithContentDescription("Bookmark chapter")[1].performClick()

        assertEquals(listOf<Pair<String, Int?>>("/b#s1.xhtml" to null), bookmarks)
    }

    @Test
    fun novelContentsTitlesLight() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelContentsTitlesDark() {
        show(darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun novelContentsTitlesFontScale() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun novelContentsTitlesPortuguese() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(darkTheme: Boolean = false) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface {
                    ReaderChaptersPanel(
                        chapters = contents.map { entry -> entry.toReaderItem() },
                        currentPath = "/b#s1.xhtml",
                        onPick = { path -> picked += path },
                        onBookmark = { path, color -> bookmarks += path to color },
                    )
                }
            }
        }
    }
}
