package eu.kanade.tachiyomi.feature.library.components

import android.graphics.Bitmap
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAMES = 12

// The headers' collapse arrows turn on their own; the rest of the screen is what must not move by steps.
private const val ARROW_WIDTH = 56

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1600dp-mdpi")
class LibraryFoldMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isFirstCollapsed by mutableStateOf(false)

    @Test
    fun `folding and unfolding a category slides what is below it`() = foldsInSteps(isInTransition = false)

    // The shell lays its pages out under the shared covers' transition, which measures everything twice.
    @Test
    fun `folding slides what is below it under the shared covers' transition`() = foldsInSteps(isInTransition = true)

    @Test
    fun `with reduced motion folding moves everything at once`() {
        show(isInTransition = false, isReduced = true)

        assertNoSteps { isFirstCollapsed = true }
        assertNoSteps { isFirstCollapsed = false }
    }

    private fun foldsInSteps(isInTransition: Boolean) {
        show(isInTransition = isInTransition, isReduced = false)

        val unfolded = secondHeaderTop()
        val folding = tops { isFirstCollapsed = true }
        val folded = secondHeaderTop()
        val unfolding = tops { isFirstCollapsed = false }

        assertTrue(folded < unfolded)
        assertEquals(unfolded, secondHeaderTop())
        assertSlides(tops = folding, ends = folded..unfolded)
        assertSlides(tops = unfolding.reversed(), ends = folded..unfolded)
    }

    private fun tops(change: () -> Unit): List<Float> {
        composeRule.mainClock.autoAdvance = false
        change()

        val tops =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                secondHeaderTop()
            }

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        return tops
    }

    // It goes one way, without a jump to the end or past it.
    private fun assertSlides(
        tops: List<Float>,
        ends: ClosedFloatingPointRange<Float>,
    ) {
        assertEquals(tops.sortedDescending(), tops)
        assertTrue("$tops in $ends", tops.all { top -> top in ends })
        assertTrue("$tops in $ends", tops.count { top -> top > ends.start && top < ends.endInclusive } > 2)
    }

    private fun secondHeaderTop(): Float {
        val header = composeRule.onNodeWithText("Category 2").fetchSemanticsNode()

        return header.boundsInRoot.top
    }

    private fun show(
        isInTransition: Boolean,
        isReduced: Boolean,
    ) {
        val page: @Composable () -> Unit = {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    CompositionLocalProvider(LocalReduceMotion provides isReduced) {
                        LibrarySectionsGrid(
                            model =
                                LibraryGridModel(
                                    sections =
                                        listOf(
                                            section(id = 1L, isCollapsed = isFirstCollapsed),
                                            section(id = 2L),
                                        ),
                                    display = LibraryDisplaySettings(),
                                    coverRatios = emptyMap(),
                                ),
                            actions = LibraryGridActions(),
                        )
                    }
                }
            }
        }

        composeRule.setContent {
            if (isInTransition) {
                SharedTransitionLayout { page() }
            } else {
                page()
            }
        }
    }

    // Every frame after [change] must show the screen as it was before or as it ends up, never in between.
    private fun assertNoSteps(change: () -> Unit) {
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val before = screen()

        composeRule.mainClock.autoAdvance = false

        change()
        val frames =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                screen()
            }

        composeRule.mainClock.advanceTimeBy(2_000L)
        val settled = screen()

        assertFalse(before.sameAs(settled))
        assertEquals(
            emptyList<Int>(),
            frames.indices.filterNot { index -> frames[index].sameAs(before) || frames[index].sameAs(settled) },
        )
    }

    private fun screen(): Bitmap {
        val full = composeRule.onRoot().captureToImage().asAndroidBitmap()

        return Bitmap.createBitmap(full, ARROW_WIDTH, 0, full.width - ARROW_WIDTH, full.height)
    }

    private fun section(
        id: Long,
        isCollapsed: Boolean = false,
    ): LibrarySection =
        LibrarySection(
            key = LibraryGroupKey.Category(LibraryCategory(id = id, name = "Category $id", order = id.toInt())),
            title = "Category $id",
            collapseKey = id.toString(),
            isCollapsed = isCollapsed,
            entries =
                (1..5).map { index ->
                    LibraryEntryItem(
                        id = id * 100 + index,
                        key = WorkKey(sourceId = id, path = "/$index"),
                        title = "Work $id.$index",
                        kind = MediaKind.MANGA,
                    )
                },
        )
}
