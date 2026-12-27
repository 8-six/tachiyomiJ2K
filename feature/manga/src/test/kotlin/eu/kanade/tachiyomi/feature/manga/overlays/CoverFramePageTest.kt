package eu.kanade.tachiyomi.feature.manga.overlays

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.espresso.Espresso
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.state.CoverCrop
import eu.kanade.tachiyomi.feature.manga.state.CoverFile
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.crop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class CoverFramePageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val crops = mutableListOf<CoverCrop>()

    @Test
    fun `crop gives the middle when nothing moved`() {
        show()
        composeRule.onNodeWithText("Crop").performClick()

        assertEquals(listOf(CoverCrop(left = 200, top = 0, right = 600, bottom = 600)), crops)
    }

    @Test
    fun `a screen reader moves and zooms without a gesture`() {
        show()

        assertEquals(listOf("Show more of the left", "Show more of the right", "Zoom in"), actions().map { it.label })

        act("Show more of the left")
        composeRule.onNodeWithText("Crop").performClick()

        assertEquals(CoverCrop(left = 160, top = 0, right = 560, bottom = 600), crops.single())

        act("Zoom in")

        assertTrue("Show more of the top" in actions().map { it.label })
        composeRule.onNodeWithTag(COVER_FRAME_TAG).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Zoom 125%"),
        )
    }

    @Test
    fun `dragging the picture right shows more of its left`() {
        show()
        composeRule.onNodeWithTag(COVER_FRAME_TAG).performTouchInput { swipe(start = center, end = centerRight) }
        composeRule.onNodeWithText("Crop").performClick()

        assertTrue("left was ${crops.single().left}", crops.single().left < 200)
    }

    @Test
    fun `the frame survives a recreated screen`() {
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent { Window(isDark = false) }
        act("Show more of the left")
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText("Crop").performClick()

        assertEquals(160, crops.single().left)
    }

    @Test
    fun `the framed part of the file becomes the cover`() {
        val framed =
            dialogEvents(halves(width = 300, height = 300)) { composeRule.onNodeWithText("Crop").performClick() }

        val bytes = (framed.single() as EntryEditEvent.CoverFramed).bytes
        val cover = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

        assertEquals(200 to 300, cover.width to cover.height)
        assertTrue(Color.red(cover.getPixel(10, 150)) > 200)
        assertTrue(Color.blue(cover.getPixel(190, 150)) > 200)
    }

    @Test
    fun `use as is keeps the picked file`() {
        val framed =
            dialogEvents(halves(width = 300, height = 300)) { composeRule.onNodeWithText("Use as is").performClick() }

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.CoverUsedWhole), framed)
    }

    @Test
    fun `a photo over the limit is made to fit when used whole`() {
        val photo = noise(side = 2_000)
        val events = dialogEvents(photo) { composeRule.onNodeWithText("Use as is").performClick() }
        val bytes = (events.single() as EntryEditEvent.CoverFramed).bytes
        val cover = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

        assertTrue("photo was ${photo.size}", photo.size > WorkCustomCover.MAX_BYTES)
        assertTrue("cover was ${bytes.size}", bytes.size <= WorkCustomCover.MAX_BYTES)
        assertEquals(2_000 to 2_000, cover.width to cover.height)
    }

    @Test
    fun `a photo over the limit is made to fit when cropped`() {
        val events = dialogEvents(noise(side = 1_500)) { composeRule.onNodeWithText("Crop").performClick() }
        val bytes = (events.single() as EntryEditEvent.CoverFramed).bytes
        val cover = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

        assertTrue("cover was ${bytes.size}", bytes.size <= WorkCustomCover.MAX_BYTES)
        assertEquals(1_000 to 1_500, cover.width to cover.height)
    }

    @Test
    fun `a file that can't be shown is used as it was picked`() {
        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.CoverUsedWhole), dialogEvents(byteArrayOf(1, 2, 3)) {})
    }

    @Test
    fun `back leaves the frame`() {
        var backs = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CoverFramePage(picture = PICTURE, onBack = { backs++ }, onUseWhole = {}, onCrop = { _, _ -> })
            }
        }

        composeRule.onNodeWithContentDescription("Back to the details").performClick()
        Espresso.pressBack()

        assertEquals(2, backs)
    }

    @Test
    fun `framing the shown cover again only counts when it is cropped`() {
        val events = mutableListOf<EntryEditEvent>()
        var closes = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ShownCoverFrame(
                    model = halves(width = 300, height = 300),
                    onEvent = events::add,
                    onClose = { closes++ },
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) {
            composeRule.onAllNodes(hasTestTag(COVER_FRAME_TAG)).fetchSemanticsNodes().any()
        }

        composeRule.onNodeWithText("Use as is").performClick()
        assertEquals(emptyList<EntryEditEvent>(), events)
        assertEquals(1, closes)

        composeRule.onNodeWithText("Crop").performClick()
        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) { closes == 2 }
        assertTrue(events.single() is EntryEditEvent.CoverFramed)
    }

    @Test
    fun `a shown cover that can't be read says so`() {
        val events = mutableListOf<EntryEditEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ShownCoverFrame(model = byteArrayOf(1, 2, 3), onEvent = events::add, onClose = {})
            }
        }

        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) { events.isNotEmpty() }
        assertEquals(EntryEditEvent.CoverNotRead, events.first())
    }

    @Test
    fun coverFrame() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun coverFrameDark() {
        show(isDark = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-450dpi", fontScale = 1.3f)
    fun coverFramePtBrFontScale() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-450dpi")
    fun coverFrameLandscape() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    private fun actions(): List<CustomAccessibilityAction> =
        composeRule.onNodeWithTag(COVER_FRAME_TAG).fetchSemanticsNode().config[SemanticsActions.CustomActions]

    private fun act(label: String) {
        val move = actions().single { action -> action.label == label }

        composeRule.runOnIdle { move.action() }
        composeRule.waitForIdle()
    }

    private fun show(isDark: Boolean = false) {
        composeRule.setContent { Window(isDark = isDark) }
    }

    @Composable
    private fun Window(isDark: Boolean) {
        TachiTheme(darkTheme = isDark, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                CoverFramePage(
                    picture = PICTURE,
                    onBack = {},
                    onUseWhole = {},
                    onCrop = { _, frame -> crops += frame.crop() },
                )
            }
        }
    }

    private fun dialogEvents(
        bytes: ByteArray,
        act: () -> Unit,
    ): List<EntryEditEvent> {
        val events = mutableListOf<EntryEditEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                PickedCoverFrame(file = CoverFile.Read(bytes), onEvent = events::add)
            }
        }

        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) {
            events.isNotEmpty() ||
                composeRule.onAllNodes(hasTestTag(COVER_FRAME_TAG)).fetchSemanticsNodes().any()
        }

        act()
        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) { events.isNotEmpty() }

        return events
    }

    // Nothing compresses it, so it is as large as a busy photo.
    private fun noise(side: Int): ByteArray {
        val random = Random(seed = 1)
        val pixels = IntArray(side * side) { random.nextInt() or OPAQUE }

        return pngOf(Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888))
    }

    // Red on the left half and blue on the right one.
    private fun halves(
        width: Int,
        height: Int,
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val red = Paint()

        red.color = Color.RED
        Canvas(bitmap).run {
            drawColor(Color.BLUE)
            drawRect(0f, 0f, width / 2f, height.toFloat(), red)
        }

        return pngOf(bitmap)
    }

    private fun pngOf(bitmap: Bitmap): ByteArray {
        // Robolectric looks up the buffer classes on their first native use, and aborts the JVM when that happens on
        // one of Coil's threads. This makes it happen here.
        bitmap.copyPixelsToBuffer(ByteBuffer.allocate(bitmap.byteCount))

        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private companion object {
        const val WAIT_MILLIS = 30_000L
        const val OPAQUE = 0xFF shl 24
        const val START_COLOR = 0xFF1F5BAA.toInt()
        const val END_COLOR = 0xFFE0A030.toInt()
        val PICTURE: Bitmap by lazy {
            val bitmap = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888)
            val fill = Paint()

            fill.shader = LinearGradient(0f, 0f, 800f, 600f, START_COLOR, END_COLOR, Shader.TileMode.CLAMP)
            Canvas(bitmap).drawPaint(fill)
            bitmap
        }
    }
}
