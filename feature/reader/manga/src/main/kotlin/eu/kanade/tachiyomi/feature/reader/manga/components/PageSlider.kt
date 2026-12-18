package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.VerticalSlider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.indexOfPage
import eu.kanade.tachiyomi.feature.reader.manga.state.sliderStops
import kotlin.math.roundToInt

const val MANGA_READER_SLIDER_TAG = "manga_reader_slider"

/** The page seekbar across the bottom bar. */
@Composable
internal fun PageSlider(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slider = rememberPageSlider(state = state, onEvent = onEvent)
    val description = stringResource(R.string.manga_reader_page_slider)

    Slider(
        state = slider.state,
        onValueChange = slider.onValueChange,
        modifier =
            modifier
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .testTag(MANGA_READER_SLIDER_TAG)
                .semantics { contentDescription = description },
        enabled = slider.isEnabled,
    )
}

/** J2K's vertical seekbar of the long strips: the first page at the top, as the strip scrolls. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun VerticalPageSlider(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slider = rememberPageSlider(state = state, onEvent = onEvent)
    val description = stringResource(R.string.manga_reader_page_slider)

    VerticalSlider(
        state = slider.state,
        onValueChange = slider.onValueChange,
        modifier =
            modifier
                .sizeIn(minWidth = TachiTokens.TouchTarget)
                .testTag(MANGA_READER_SLIDER_TAG)
                .semantics { contentDescription = description },
        enabled = slider.isEnabled,
        topToBottom = true,
    )
}

private data class PageSliderHolder(
    val state: SliderState,
    val onValueChange: (Float) -> Unit,
    val isEnabled: Boolean,
)

// J2K turns pages while the seekbar is dragged, not only when it is let go; a spread is one stop.
@Composable
private fun rememberPageSlider(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
): PageSliderHolder {
    val stops = state.sliderStops
    val lastIndex = stops.lastIndex
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentStops by rememberUpdatedState(stops)
    val stop = stops.indexOfPage(state.currentPage)
    val currentStop by rememberUpdatedState(stop)
    val slider =
        remember(lastIndex) {
            SliderState(
                stop.toFloat(),
                maxOf(a = lastIndex - 1, b = 0),
                0f..maxOf(a = lastIndex, b = 1).toFloat(),
            )
        }

    LaunchedEffect(slider) {
        snapshotFlow { currentStop }.collect { current -> slider.value = current.toFloat() }
    }

    val onValueChange: (Float) -> Unit =
        remember(slider) {
            { value ->
                val picked = value.roundToInt()

                slider.value = value

                if (picked != currentStop) {
                    currentStops.getOrNull(picked)?.let { item ->
                        currentOnEvent(MangaReaderEvent.PageSelected(item.page))
                    }
                }
            }
        }

    return PageSliderHolder(
        state = slider,
        onValueChange = onValueChange,
        isEnabled = lastIndex > 0 && !state.isLoading,
    )
}
