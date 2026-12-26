package eu.kanade.tachiyomi.feature.reader.novel.screens

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_LIST_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_POSITION_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.family
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelJump
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.R as AndroidR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class NovelReaderLooksTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `nunito has its regular and bold weights set`() {
        val fonts = (NovelFont.NUNITO.family() as FontListFontFamily).fonts

        assertTrue(fonts.map { font -> font.weight }.containsAll(listOf(FontWeight.Normal, FontWeight.Bold)))
    }

    @Test
    fun `the scrolled text runs behind the hidden bars and does not move when they show`() {
        show(text = "Some text.", settings = NovelReaderSettings(isPageNumberShown = false))
        dispatchBars(isShown = true)
        val shown = composeRule.onNodeWithText("Some text.").getUnclippedBoundsInRoot().top

        dispatchBars(isShown = false)

        val list = composeRule.onNodeWithTag(NOVEL_READER_LIST_TAG).getUnclippedBoundsInRoot()

        assertEquals(shown, composeRule.onNodeWithText("Some text.").getUnclippedBoundsInRoot().top)
        assertEquals(0.dp, list.top)
        assertEquals(composeRule.onRoot().getUnclippedBoundsInRoot().bottom, list.bottom)
        assertTrue("$shown", shown >= with(composeRule.density) { STATUS_BAR_PIXELS.toDp() })
    }

    @Test
    fun `the place stands under the scrolled text`() {
        show(text = (0 until LINES).joinToString(separator = "\n") { line -> "Line $line" })
        dispatchBars(isShown = false)

        val place = composeRule.onNodeWithTag(NOVEL_READER_POSITION_TAG).fetchSemanticsNode().boundsInRoot
        val image = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val beside =
            (place.top.toInt() until image.height).flatMap { y ->
                (0 until place.left.toInt() - PILL_EDGE).map { x -> image.getPixel(x, y) }
            }

        assertEquals(1, beside.distinct().size)
    }

    @Test
    fun `the scrolled text runs behind the camera cutout too`() {
        show(text = "Some text.")
        dispatchBars(isShown = false, cutout = STATUS_BAR_PIXELS)

        val shown = composeRule.onNodeWithText("Some text.").getUnclippedBoundsInRoot().top

        assertEquals(0.dp, composeRule.onNodeWithTag(NOVEL_READER_LIST_TAG).getUnclippedBoundsInRoot().top)
        assertTrue("$shown", shown >= with(composeRule.density) { STATUS_BAR_PIXELS.toDp() })
    }

    @Test
    fun `a jump, the reported offset and the chapter end stay exact with the insets`() {
        val text = (0 until LINES).joinToString(separator = "\n") { line -> "Line $line" }
        val offset = text.indexOf("Line $JUMP_LINE\n").toLong()
        val events = mutableListOf<NovelReaderEvent>()

        show(text = text, jump = NovelJump(chapterPath = "/c1", offset = offset, id = 1L), onEvent = { events += it })
        dispatchBars(isShown = false)

        assertEquals(offset, events.filterIsInstance<NovelReaderEvent.OffsetShown>().last().offset)
        assertTrue(NovelReaderEvent.EndReached !in events)

        composeRule.onNodeWithTag(NOVEL_READER_LIST_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { scroll ->
            assertTrue(scroll(0f, FAR))
        }

        composeRule.waitForIdle()

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val last = composeRule.onNodeWithText("Line 0", substring = true).getUnclippedBoundsInRoot()

        assertTrue(NovelReaderEvent.EndReached in events)
        assertTrue("$last", last.bottom <= root.bottom - with(composeRule.density) { NAV_BAR_PIXELS.toDp() })
    }

    @Test
    fun `a restored reader stays on the line it showed, scrolled`() = restoresTheLine(NovelReadingMode.CHAPTER)

    @Test
    fun `a restored reader stays on the page it showed, paged`() = restoresTheLine(NovelReadingMode.PAGED)

    private fun restoresTheLine(mode: NovelReadingMode) {
        val text = (0 until LINES).joinToString(separator = "\n") { line -> "Line $line" }
        var state by
            mutableStateOf(
                NovelReaderUiState(
                    isLoading = false,
                    title = "Book",
                    chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = text)),
                    currentChapterPath = "/c1",
                    settings = NovelReaderSettings(defaultReadingMode = mode),
                    jump = NovelJump(chapterPath = "/c1", offset = 0L, id = 1L),
                ),
            )
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent {
            TachiTheme(dynamicColor = false) {
                NovelReaderContent(state = state, onEvent = { state = state.reduce(it) }, onBack = {})
            }
        }

        composeRule.onRoot().performTouchInput {
            if (mode == NovelReadingMode.PAGED) swipeLeft() else swipeUp()
        }

        composeRule.waitForIdle()
        val read = state.offset

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        assertTrue("$read", read > 0L)
        assertEquals(read, state.offset)
    }

    private fun show(
        text: String,
        jump: NovelJump? = null,
        settings: NovelReaderSettings = NovelReaderSettings(),
        onEvent: (NovelReaderEvent) -> Unit = {},
    ) {
        val state =
            NovelReaderUiState(
                isLoading = false,
                title = "Book",
                chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = text)),
                currentChapterPath = "/c1",
                jump = jump,
                settings = settings,
            )

        composeRule.setContent {
            TachiTheme(dynamicColor = false) { NovelReaderContent(state = state, onEvent = onEvent, onBack = {}) }
        }
    }

    private fun dispatchBars(
        isShown: Boolean,
        cutout: Int = 0,
    ) {
        composeRule.runOnUiThread {
            val bars =
                listOf(
                    WindowInsetsCompat.Type.statusBars() to Insets.of(0, STATUS_BAR_PIXELS, 0, 0),
                    WindowInsetsCompat.Type.navigationBars() to Insets.of(0, 0, 0, NAV_BAR_PIXELS),
                )
            val builder =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, cutout, 0, 0))

            bars.forEach { (type, bar) ->
                builder
                    .setInsets(type, if (isShown) bar else Insets.NONE)
                    .setInsetsIgnoringVisibility(type, bar)
                    .setVisible(type, isShown)
            }

            val content = composeRule.activity.findViewById<ViewGroup>(AndroidR.id.content)

            ViewCompat.dispatchApplyWindowInsets(content.getChildAt(0), builder.build())
        }

        composeRule.waitForIdle()
    }

    private companion object {
        const val STATUS_BAR_PIXELS = 140
        const val NAV_BAR_PIXELS = 135
        const val LINES = 200

        // The pixels its smooth edge spills into.
        const val PILL_EDGE = 2
        const val JUMP_LINE = 50
        const val FAR = 100_000f
    }
}
