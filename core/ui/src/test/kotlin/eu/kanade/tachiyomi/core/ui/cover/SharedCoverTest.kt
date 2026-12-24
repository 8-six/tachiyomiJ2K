package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Two green tiles of one work side by side, and a page that holds its red cover lower down. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SharedCoverTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val work = WorkKey(sourceId = 1L, path = "/a")
    private var isOpen by mutableStateOf(false)
    private var dragged by mutableFloatStateOf(0f)
    private var hasBadge = false
    private val flights = CoverFlights()
    private val selection = SharedCoverSelection()

    @Test
    fun `the header's cover leaves from the tapped tile alone`() {
        show(origin = "second")
        move(open = true, frames = FIRST_FRAMES)

        // The same work shows in two tiles: the header starts at the tapped one, not the first.
        val seen = screen()

        assertTrue("$seen", seen.isRed(x = SECOND_LEFT + COVER / 2, y = COVER / 2))
        assertFalse("$seen", seen.isRed(x = COVER / 2, y = COVER / 2))
        assertTrue(isFlying("second"))

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        // Landed, it is drawn by its page again.
        assertTrue(screen().isRed(x = COVER / 2, y = HEADER_TOP + COVER / 2))
        assertFalse(isFlying("second"))
    }

    @Test
    fun `a list's cover leaves only from the touched tile, and goes back to it`() {
        show(origin = "second", isList = true)

        composeRule.onNodeWithTag(SECOND_TILE).performTouchInput { down(center) }
        composeRule.waitForIdle()
        move(open = true, frames = FIRST_FRAMES)

        assertEquals("second", selection.originOf(work = work, fallback = "none"))
        assertTrue(screen().isRed(x = SECOND_LEFT + COVER / 2, y = COVER / 2))

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        move(open = false, frames = RETURN_FRAMES)

        // On the way back the tile's cover is still between the header's place and its own.
        val seen = screen()
        val greens =
            (0 until seen.height).filter { y -> (0 until seen.width).any { x -> seen[x, y].isGreen() } }

        assertTrue("$greens", greens.last() in COVER + 1 until HEADER_TOP + COVER)
    }

    @Test
    fun `a back gesture carries the cover at its own pace`() {
        drag()

        val seen = screen()
        val top =
            (0 until seen.height).first { y -> (0 until seen.width).any { x -> seen[x, y].isGreen() } }

        // About halfway from the header's place to the tile's, at the top; a spring would be there already.
        assertTrue("$top", top in HEADER_TOP / 3..HEADER_TOP * 2 / 3)
    }

    @Test
    fun `a badge waits for the cover that a back gesture brings`() {
        hasBadge = true
        selection.touched = SharedCoverKey(work = work, origin = "second")
        drag()

        val halfway = screen()

        assertTrue("$halfway", isFlying("second"))
        assertFalse("$halfway", halfway.isBlue(x = SECOND_LEFT + COVER / 2, y = COVER / 2))

        composeRule.runOnIdle { dragged = NEARLY_THERE }
        composeRule.waitForIdle()

        val landing = screen()

        assertTrue("$landing", landing.isBlue(x = SECOND_LEFT + COVER / 2, y = COVER / 2))
    }

    @Test
    fun `an untouched list shares nothing`() {
        show(origin = "second", isList = true)
        assertNothingFlies()
    }

    @Test
    fun `without an origin or a matching tile nothing is shared`() {
        show(origin = null)
        assertNothingFlies()
    }

    @Test
    fun `reduce motion leaves the covers where they are`() {
        show(origin = "second", isReduced = true)
        assertNothingFlies()
    }

    @Test
    fun `outside the shell's pages the modifier does nothing`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Box(modifier = Modifier.sharedCover(work = work, origin = "first").size(COVER.dp).testTag(HEADER))
            }
        }

        composeRule.onNodeWithTag(HEADER).assertExists()
    }

    private fun drag() {
        val pages = SeekableTransitionState(true)

        composeRule.setContent {
            LaunchedEffect(dragged) { if (dragged > 0f) pages.seekTo(fraction = dragged, targetState = false) }
            Pages(
                transition = rememberTransition(transitionState = pages, label = "pages"),
                origin = "second",
                dragSpec = { easing -> tween(durationMillis = DRAG_MILLIS, easing = easing) },
            )
        }

        // A finger never starts halfway.
        for (fraction in listOf(HALFWAY / 2f, HALFWAY)) {
            composeRule.runOnIdle { dragged = fraction }
            composeRule.waitForIdle()
        }
    }

    private fun assertNothingFlies() {
        move(open = true, frames = FIRST_FRAMES)

        assertFalse(isFlying("second"))
        assertFalse(screen().isRed(x = SECOND_LEFT + COVER / 2, y = COVER / 2))
    }

    private fun isFlying(origin: String): Boolean = flights.isFlying(SharedCoverKey(work = work, origin = origin))

    private fun move(
        open: Boolean,
        frames: Int,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            isOpen = open
            // Nothing here draws from the flag, so the frames alone would not see it change.
            Snapshot.sendApplyNotifications()
        }

        repeat(frames) { composeRule.mainClock.advanceTimeByFrame() }
    }

    private fun screen(): PixelMap = composeRule.onRoot().captureToImage().toPixelMap()

    private fun PixelMap.isRed(
        x: Int,
        y: Int,
    ): Boolean = this[x, y].let { color -> color.red > 0.9f && color.green < 0.1f && color.blue < 0.1f }

    private fun PixelMap.isBlue(
        x: Int,
        y: Int,
    ): Boolean = this[x, y].let { color -> color.blue > color.red + BLUER && color.blue > color.green + BLUER }

    // Whole, not one that fades with its page.
    private fun Color.isGreen(): Boolean = green > 0.9f && red < 0.1f && blue < 0.1f

    private fun show(
        origin: String?,
        isReduced: Boolean = false,
        isList: Boolean = false,
    ) {
        composeRule.setContent {
            Pages(
                transition = updateTransition(targetState = isOpen, label = "pages"),
                origin = origin,
                isReduced = isReduced,
                isList = isList,
            )
        }
    }

    @Suppress("LongParameterList") // What each test sets of the two pages.
    @Composable
    private fun Pages(
        transition: Transition<Boolean>,
        origin: String?,
        isReduced: Boolean = false,
        isList: Boolean = false,
        dragSpec: (Easing) -> FiniteAnimationSpec<Float>? = { null },
    ) {
        val fade = dragSpec(LinearEasing) ?: spring(stiffness = Spring.StiffnessMediumLow)

        TachiTheme(dynamicColor = false) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White).drawsCoverFlights(flights)) {
                transition.AnimatedContent(
                    // A fade alone: the default's scale would move the pages themselves.
                    transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
                ) { isDetails ->
                    val page = remember { SharedCoverPage(scope = this, dragSpec = dragSpec) }

                    CompositionLocalProvider(
                        LocalCoverFlights provides flights,
                        LocalSharedCoverPage provides page,
                        LocalReduceMotion provides isReduced,
                        LocalSharedCoverSelection provides selection,
                    ) {
                        Box(modifier = Modifier.fillMaxSize().sharedCoverPage(page)) {
                            if (isDetails) Header(origin = origin) else Tiles(isList = isList)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Header(origin: String?) {
        Box(
            modifier =
                Modifier
                    .offset(y = HEADER_TOP.dp)
                    .sharedCover(work = work, origin = origin)
                    .size(COVER.dp)
                    .background(Color.Red),
        )
    }

    @Composable
    private fun Tiles(isList: Boolean) {
        Box(modifier = Modifier.fillMaxSize()) {
            listOf("first" to 0, "second" to SECOND_LEFT).forEach { (place, left) ->
                val cover =
                    if (isList) {
                        Modifier.tileSharedCover(work = work, origin = place, shape = RectangleShape)
                    } else {
                        Modifier.sharedCover(work = work, origin = place)
                    }

                Box(
                    modifier =
                        Modifier
                            .offset(x = left.dp)
                            .touchesSharedCover(work = work, origin = place)
                            .then(cover)
                            .size(COVER.dp)
                            .background(Color.Green)
                            .testTag(place),
                ) {
                    val flight = tileCoverFlight(work = work, origin = place, shape = RectangleShape)

                    if (hasBadge) Box(modifier = flight.over.fillMaxSize().background(Color.Blue))
                }
            }
        }
    }

    private companion object {
        const val HEADER = "header"
        const val SECOND_TILE = "second"
        const val COVER = 50
        const val SECOND_LEFT = 200
        const val HEADER_TOP = 200
        const val FIRST_FRAMES = 2
        const val RETURN_FRAMES = 6
        const val DRAG_MILLIS = 300
        const val HALFWAY = 0.5f
        const val NEARLY_THERE = 0.95f
        const val BLUER = 0.3f
    }
}
