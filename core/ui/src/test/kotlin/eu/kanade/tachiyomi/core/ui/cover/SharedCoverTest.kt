package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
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

@OptIn(ExperimentalSharedTransitionApi::class)
@RunWith(RobolectricTestRunner::class)
class SharedCoverTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val work = WorkKey(sourceId = 1L, path = "/a")
    private var isOpen by mutableStateOf(false)
    private var transition: SharedTransitionScope? = null

    @Test
    fun `the header's cover leaves from the tapped tile alone`() {
        show(origin = "second")

        val start = openAndReadHeaderLeft()

        // The same work shows in two tiles: the header starts at the tapped one, not the first.
        assertTrue("$start", start > SECOND_LEFT / 2)
        assertTrue(checkNotNull(transition).isTransitionActive)
    }

    @Test
    fun `without an origin or a matching tile nothing is shared`() {
        show(origin = null)

        assertEquals(0f, openAndReadHeaderLeft(), 0f)
        assertFalse(checkNotNull(transition).isTransitionActive)
    }

    @Test
    fun `reduce motion leaves the covers where they are`() {
        show(origin = "second", isReduced = true)

        assertEquals(0f, openAndReadHeaderLeft(), 0f)
        assertFalse(checkNotNull(transition).isTransitionActive)
    }

    @Test
    fun `outside a shared transition the modifier does nothing`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Box(modifier = Modifier.sharedCover(work = work, origin = "first").size(COVER.dp).testTag(HEADER))
            }
        }

        composeRule.onNodeWithTag(HEADER).assertExists()
    }

    private fun openAndReadHeaderLeft(): Float {
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { isOpen = true }
        // The first frame the header is there, before it has had time to travel.
        var seen = emptyList<Float>()
        var frames = 0

        while (seen.isEmpty() && frames < FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            frames++
            seen =
                composeRule
                    .onAllNodesWithTag(HEADER)
                    .fetchSemanticsNodes()
                    .map { node -> node.positionInRoot.x }
        }

        val left = seen.single()

        return with(composeRule.density) { left.toDp().value }
    }

    private fun show(
        origin: String?,
        isReduced: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    val host = this

                    SideEffect { transition = host }

                    AnimatedContent(
                        targetState = isOpen,
                        // A fade alone: the default's scale would move the pages themselves.
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "pages",
                    ) { isDetails ->
                        val page = this

                        CompositionLocalProvider(
                            LocalSharedCoverTransition provides host,
                            LocalSharedCoverPage provides page,
                            LocalReduceMotion provides isReduced,
                        ) {
                            if (isDetails) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .offset(y = SECOND_LEFT.dp)
                                                .sharedCover(work = work, origin = origin)
                                                .size(COVER.dp)
                                                .testTag(HEADER),
                                    )
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.sharedCover(work = work, origin = "first").size(COVER.dp))
                                    Box(
                                        modifier =
                                            Modifier
                                                .offset(x = SECOND_LEFT.dp)
                                                .sharedCover(work = work, origin = "second")
                                                .size(COVER.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val HEADER = "header"
        const val COVER = 50
        const val SECOND_LEFT = 200
        const val FRAMES = 30
    }
}
