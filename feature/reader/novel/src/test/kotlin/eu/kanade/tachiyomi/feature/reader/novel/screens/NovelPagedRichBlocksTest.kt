package eu.kanade.tachiyomi.feature.reader.novel.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.novel.document.ResourceKey
import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_IMAGE_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_TABLE_TAG
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.imageSizes
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class NovelPagedRichBlocksTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sources = mutableMapOf<ResourceKey, String>()

    private val imageHtml =
        "<p>The archivist unrolled the chart on the table.</p>" +
            "<p><img src='https://example.org/map.png' width='600' height='300' alt='River map'></p>" +
            "<p>They set out at dawn.</p>"

    private val tableHtml =
        "<p>Fares across the river.</p>" +
            "<table><tr><th>Town</th><th>Days</th><th>Note</th></tr>" +
            "<tr><td>Westford</td><td>3</td><td>By the old road</td></tr>" +
            "<tr><td>Harrow</td><td>5</td><td>Ferry in summer</td></tr></table>" +
            "<p>They set out at dawn.</p>"

    private val imageChapter = chapter(html = imageHtml)

    private val tableChapter = chapter(html = tableHtml)

    @Test
    fun tappingAPagedIllustrationOpensIt() {
        val events = mutableListOf<NovelReaderEvent>()

        show(imageState(), onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_IMAGE_TAG).assertHeightIsAtLeast(100.dp).performTouchInput { click() }

        assertTrue(
            NovelReaderToolEvent.ImageTapped(source = "https://example.org/map.png", description = "River map") in
                events,
        )
    }

    @Test
    fun thePagedTableIsDrawnAsAGridWithItsCells() {
        show(tableState())

        composeRule
            .onNodeWithTag(NOVEL_TABLE_TAG)
            .assertHeightIsAtLeast(60.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(AnnotatedString(tableText()))))
    }

    @Test
    fun novelPagedImageLight() {
        show(imageState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelPagedTableLight() {
        show(tableState())
        composeRule.onRoot().captureRoboImage()
    }

    private fun chapter(html: String): NovelChapterText {
        val document =
            NovelChapterParser.parse(html = html, registerResource = { key, uri -> sources[key] = uri })

        return NovelChapterText(
            path = "/c1",
            title = "Chapter 1",
            text = document.text,
            document = document,
            imageSources = sources.toMap(),
            imageSizes = imageSizes(document = document, sources = sources),
        )
    }

    private fun imageState(): NovelReaderUiState = paged(loaded(imageChapter))

    private fun tableState(): NovelReaderUiState = paged(loaded(tableChapter))

    private fun loaded(chapter: NovelChapterText): NovelReaderUiState =
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapters = listOf(chapter),
            currentChapterPath = chapter.path,
            hasNextChapter = true,
        )

    private fun paged(state: NovelReaderUiState): NovelReaderUiState =
        state.copy(settings = state.settings.copy(seriesReadingMode = NovelReadingMode.PAGED))

    private fun tableText(): String {
        val text = tableChapter.text

        return text.substring(
            startIndex = text.indexOf("Town"),
            endIndex = text.indexOf("summer") + "summer".length,
        )
    }

    private fun show(
        state: NovelReaderUiState,
        onEvent: (NovelReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            WithImages {
                TachiTheme(darkTheme = false, dynamicColor = false) {
                    NovelReaderContent(state = state, onEvent = onEvent, onBack = {})
                }
            }
        }
    }

    @Composable
    private fun WithImages(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { map },
            content = content,
        )
    }

    private companion object {
        val map = drawnMap().asImage()

        fun drawnMap(): Bitmap {
            val bitmap = Bitmap.createBitmap(120, 60, Bitmap.Config.ARGB_8888)
            val ink =
                Paint().apply {
                    color = 0xFF3A6EA5.toInt()
                    strokeWidth = 6f
                }

            bitmap.eraseColor(0xFFE8DCC0.toInt())
            Canvas(bitmap).drawLine(0f, 40f, 120f, 20f, ink)

            return bitmap
        }
    }
}
