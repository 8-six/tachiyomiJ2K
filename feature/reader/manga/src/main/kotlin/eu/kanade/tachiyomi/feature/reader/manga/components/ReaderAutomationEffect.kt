package eu.kanade.tachiyomi.feature.reader.manga.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.AutomationClock
import eu.kanade.tachiyomi.feature.reader.manga.state.AutomationConfig
import eu.kanade.tachiyomi.feature.reader.manga.state.AutomationStep
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderAction
import eu.kanade.tachiyomi.feature.reader.manga.state.advance
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/**
 * Runs J2K's hands-free reading while it is on: a long [strip] scrolls every display frame and moves on to the next
 * chapter once it cannot scroll further; a pager, with no [strip], turns to the next page on the flip interval.
 */
@Composable
internal fun ReaderAutomationEffect(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    strip: ScrollableState? = null,
) {
    val density = LocalDensity.current.density
    val context = LocalContext.current
    val currentState = rememberUpdatedState(state)
    val currentOnEvent = rememberUpdatedState(onEvent)

    LaunchedEffect(state.isAutomationRunning, strip) {
        if (state.isAutomationRunning) {
            val runner =
                AutomationRunner(state = currentState, onEvent = currentOnEvent, strip = strip, density = density)

            if (runner.runUntilFinished()) showFinished(context)
        }
    }
}

private class AutomationRunner(
    private val state: State<MangaReaderUiState>,
    private val onEvent: State<(MangaReaderEvent) -> Unit>,
    private val strip: ScrollableState?,
    private val density: Float,
) {
    /** Returns true when the reader's end or the duration stopped automation, rather than the user. */
    suspend fun runUntilFinished(): Boolean {
        var clock = AutomationClock()
        var last = withFrameMillis { frame -> frame }
        var isFinished = false

        while (currentCoroutineContext().isActive && !isFinished) {
            val now = withFrameMillis { frame -> frame }
            val shown = state.value
            val tick =
                clock.advance(
                    frameMillis = now - last,
                    config = AutomationConfig.from(settings = shown.settings, density = density),
                    canScroll = strip?.canScrollForward == true,
                )
            val isStripEnd = tick.step == AutomationStep.Flip && strip != null && !shown.hasNextChapter

            last = now
            clock = tick.clock
            isFinished = shown.isAtEndOfReader || tick.step == AutomationStep.Stop || isStripEnd

            if (!isFinished) perform(step = tick.step, shown = shown)
        }

        if (isFinished) onEvent.value(MangaReaderEvent.AutomationStopped)

        return isFinished
    }

    private suspend fun perform(
        step: AutomationStep,
        shown: MangaReaderUiState,
    ) {
        when (step) {
            is AutomationStep.Scroll -> strip?.scrollBy(step.pixels)
            AutomationStep.Flip -> onEvent.value(flipEvent(shown))
            AutomationStep.Stop, AutomationStep.Wait -> Unit
        }
    }

    // A strip that reached its bottom opens the next chapter, as J2K's webtoon viewer does on its next move.
    private fun flipEvent(shown: MangaReaderUiState): MangaReaderEvent =
        if (strip != null && shown.hasNextChapter) {
            MangaReaderEvent.NextChapterRequested
        } else {
            MangaReaderEvent.ActionRequested(ReaderAction.NEXT)
        }
}

private fun showFinished(context: Context) {
    Toast.makeText(context, R.string.manga_reader_automation_finished, Toast.LENGTH_SHORT).show()
}
