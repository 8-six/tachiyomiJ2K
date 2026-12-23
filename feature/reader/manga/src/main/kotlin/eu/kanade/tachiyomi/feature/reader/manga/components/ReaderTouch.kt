package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent

// J2K hides the zones at the first touch, which still reaches the page.
internal fun Modifier.dismissTapZonesOnTouch(
    isShown: Boolean,
    onEvent: (MangaReaderEvent) -> Unit,
): Modifier =
    if (isShown) {
        pointerInput(onEvent) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onEvent(MangaReaderEvent.TapZonesDismissed)
            }
        }
    } else {
        this
    }

// J2K stops hands-free reading as soon as a finger touches the page, before the touch scrolls or taps.
internal fun Modifier.stopAutomationOnTouch(
    isRunning: Boolean,
    onEvent: (MangaReaderEvent) -> Unit,
): Modifier =
    if (isRunning) {
        pointerInput(onEvent) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onEvent(MangaReaderEvent.AutomationStopped)
            }
        }
    } else {
        this
    }
