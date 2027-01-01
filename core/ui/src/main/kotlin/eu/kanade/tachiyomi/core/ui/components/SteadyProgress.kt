package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import kotlinx.coroutines.flow.first

private const val SECOND = 1_000_000_000f

/**
 * [progress] to draw, moving on between its steps, see [SteadyPace]. It is read while drawing, so a download moves
 * without composing anything, and nothing runs while it waits. With reduced motion it is [progress] as it is.
 *
 * @param progress how much is done, as it is known now.
 * @param start what is shown first, where the screen already had something else than [progress].
 */
@Composable
fun rememberSteadyProgress(
    progress: Float,
    start: Float = progress,
): () -> Float {
    val latest by rememberUpdatedState(progress)

    if (LocalReduceMotion.current) return { latest }

    val pace = remember { SteadyPace(start) }
    val shown = remember { mutableFloatStateOf(start) }

    LaunchedEffect(pace) {
        var last = withFrameNanos { now -> now }

        while (true) {
            if (pace.isSettled) snapshotFlow { latest }.first { value -> value != pace.reached }

            withFrameNanos { now ->
                pace.advance(seconds = (now - last) / SECOND, progress = latest)
                shown.floatValue = pace.shown
                last = now
            }
        }
    }

    return { shown.floatValue }
}
