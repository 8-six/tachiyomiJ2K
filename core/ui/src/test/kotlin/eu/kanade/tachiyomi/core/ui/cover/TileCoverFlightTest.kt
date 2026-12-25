package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TILE = "tile"
private const val SIDE = 100
private const val AWAY = 300
private const val FADE_MILLIS = 300
private const val EARLY_FRAMES = 3
private const val BACK_FRAMES = 7
private const val BADGE_AT = 5
private const val LANDING_FRAMES = 60
private const val PAST_TILE = SIDE + 8
private const val EMPTY_AT = 95

/** A tile with a grey place for its cover and a blue badge over it, opening a page that holds the red cover. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class TileCoverFlightTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val work = WorkKey(sourceId = 1L, path = "/a")
    private var isOpen by mutableStateOf(false)
    private val selection = SharedCoverSelection()
    private val returning = mutableListOf<Boolean>()

    @Test
    fun `the badge leaves with its page and the tile's place stays empty on the way back`() {
        show()
        composeRule.onNodeWithTag(TILE).performTouchInput { down(center) }
        composeRule.waitForIdle()

        // In its first frames the cover still lies over the tile: the badge is seen above it, not gone at once.
        frames(open = true, count = 2) {
            val badge = pixel(BADGE_AT, BADGE_AT)

            assertTrue("$badge", badge.blue > badge.red)
        }

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(listOf(false), returning.distinct())
        returning.clear()

        // Half way back the cover has not arrived, and nothing stands in for it.
        frames(open = false, count = BACK_FRAMES) { frame ->
            if (frame >= EARLY_FRAMES) {
                assertEquals("frame $frame", Color.White, pixel(EMPTY_AT, EMPTY_AT))
                assertEquals("badge in frame $frame", Color.White, pixel(BADGE_AT, BADGE_AT))
            }
        }

        // What dims a cover must know the way back from the way there.
        assertTrue("$returning", true in returning)
    }

    @Test
    fun `nothing shows over the tile before the cover is back in its place`() {
        show()
        composeRule.onNodeWithTag(TILE).performTouchInput { down(center) }
        composeRule.waitForIdle()
        frames(open = true, count = 1) {}
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        var hung = 0

        frames(open = false, count = LANDING_FRAMES) { frame ->
            // The cover still reaches past the tile's corner.
            if (frame >= EARLY_FRAMES && pixel(PAST_TILE, PAST_TILE).isReddish()) {
                hung += 1
                assertEquals("badge in frame $frame", Color.White, pixel(BADGE_AT, BADGE_AT))
            }
        }

        assertTrue("the cover was never seen on its way", hung > 0)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(Color.Blue, pixel(BADGE_AT, BADGE_AT))
    }

    private fun Color.isReddish(): Boolean = red > green && red > blue

    private fun frames(
        open: Boolean,
        count: Int,
        check: (frame: Int) -> Unit,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            isOpen = open
            Snapshot.sendApplyNotifications()
        }

        repeat(count) { frame ->
            composeRule.mainClock.advanceTimeByFrame()
            check(frame)
        }
    }

    private fun pixel(
        x: Int,
        y: Int,
    ): Color {
        val image = composeRule.onRoot().captureToImage()

        return Color(image.asAndroidBitmap().getPixel(x, y))
    }

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                val flights = remember { CoverFlights() }

                Box(modifier = Modifier.fillMaxSize().background(Color.White).drawsCoverFlights(flights)) {
                    AnimatedContent(
                        targetState = isOpen,
                        transitionSpec = { fadeIn(tween(FADE_MILLIS)) togetherWith fadeOut(tween(FADE_MILLIS)) },
                        label = "pages",
                    ) { isDetails ->
                        val page = remember { SharedCoverPage(this) }

                        CompositionLocalProvider(
                            LocalCoverFlights provides flights,
                            LocalSharedCoverPage provides page,
                            LocalSharedCoverSelection provides selection,
                        ) {
                            Box(modifier = Modifier.sharedCoverPage(page)) { if (isDetails) Details() else Tile() }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Details() {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .offset(x = AWAY.dp, y = AWAY.dp)
                        .sharedCover(work = work, origin = TILE)
                        .size(SIDE.dp)
                        .background(Color.Red),
            )
        }
    }

    @Composable
    private fun Tile() {
        val flight = tileCoverFlight(work = work, origin = TILE, shape = RectangleShape)

        SideEffect { if (flight.isMoving) returning += flight.isReturning }
        val ground = if (flight.isMoving) Color.Transparent else Color.Gray

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .touchesSharedCover(work = work, origin = TILE)
                        .size(SIDE.dp)
                        .background(ground)
                        .testTag(TILE),
            ) {
                Box(
                    modifier =
                        Modifier
                            .tileSharedCover(work = work, origin = TILE, shape = RectangleShape)
                            .fillMaxSize()
                            .background(Color.Red),
                )
                Box(modifier = flight.over.size((BADGE_AT * 2).dp).background(Color.Blue))
            }
        }
    }
}
