package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.StripZoomState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class StripZoomTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val strip =
        MangaReaderUiState(
            isLoading = false,
            pages = listOf("1", "2", "3"),
            viewerFlags = ReadingMode.WEBTOON.flagValue,
        )

    @Test
    fun doubleTapZoomsTheStripTwiceAndBackOut() {
        val zoom = StripZoomState()
        val events = mutableListOf<MangaReaderEvent>()

        show(strip, zoom = zoom, onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { doubleClick(center) }
        composeRule.waitForIdle()

        assertEquals(2f, zoom.scale, SCALE_TOLERANCE)

        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { doubleClick(center) }
        composeRule.waitForIdle()

        assertEquals(1f, zoom.scale, SCALE_TOLERANCE)
        assertTrue(events.none { event -> event is MangaReaderEvent.Tapped })
    }

    @Test
    fun pinchZoomsUnlessItIsDisabled() {
        val zoom = StripZoomState()

        show(strip, zoom = zoom)
        spread()

        assertTrue(zoom.scale > 1.5f)
    }

    @Test
    fun disabledPinchLeavesTheStripAlone() {
        val zoom = StripZoomState()

        show(strip.copy(settings = MangaReaderSettings(isWebtoonPinchZoomDisabled = true)), zoom = zoom)
        spread()

        assertEquals(1f, zoom.scale, SCALE_TOLERANCE)
    }

    @Test
    fun zoomOutShrinksTheStripUntilItIsTurnedOff() {
        val zoom = StripZoomState()
        var state by mutableStateOf(strip.copy(settings = MangaReaderSettings(isWebtoonZoomOutEnabled = true)))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MangaWebtoonViewer(state = state, zoom = zoom, pageColorFilter = null, onEvent = {})
            }
        }

        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput {
            pinch(
                start0 = center - Offset(x = 0f, y = 200f),
                end0 = center - Offset(x = 0f, y = 20f),
                start1 = center + Offset(x = 0f, y = 200f),
                end1 = center + Offset(x = 0f, y = 20f),
            )
        }

        composeRule.waitForIdle()

        assertEquals(0.5f, zoom.scale, SCALE_TOLERANCE)

        state = state.copy(settings = MangaReaderSettings(isWebtoonZoomOutEnabled = false))
        composeRule.waitForIdle()

        assertEquals(1f, zoom.scale, SCALE_TOLERANCE)
    }

    private fun spread() {
        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput {
            pinch(
                start0 = center - Offset(x = 0f, y = 20f),
                end0 = center - Offset(x = 0f, y = 200f),
                start1 = center + Offset(x = 0f, y = 20f),
                end1 = center + Offset(x = 0f, y = 200f),
            )
        }

        composeRule.waitForIdle()
    }

    private fun show(
        state: MangaReaderUiState,
        zoom: StripZoomState,
        onEvent: (MangaReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MangaWebtoonViewer(state = state, zoom = zoom, pageColorFilter = null, onEvent = onEvent)
            }
        }
    }

    private companion object {
        const val SCALE_TOLERANCE = 0.01f
    }
}
