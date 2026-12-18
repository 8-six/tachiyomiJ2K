package eu.kanade.tachiyomi.feature.reader.manga.state

import kotlin.math.floor

/**
 * J2K's `ReaderAutomation` timing as a pure value: a long strip scrolls a little every frame, keeping the
 * sub-pixel rest for the next one; a pager, or a strip that cannot scroll further, turns on the flip interval.
 */
data class AutomationClock(
    val runMillis: Long = 0L,
    val sinceFlipMillis: Long = 0L,
    val carry: Float = 0f,
)

private const val MILLIS_PER_SECOND = 1_000f

fun AutomationClock.advance(
    frameMillis: Long,
    config: AutomationConfig,
    canScroll: Boolean,
): AutomationTick {
    val run = runMillis + frameMillis.coerceAtLeast(0L)
    val isOver = config.limitMillis > 0 && run >= config.limitMillis

    return when {
        isOver -> {
            AutomationTick(clock = copy(runMillis = run), step = AutomationStep.Stop)
        }

        canScroll -> {
            val total = carry + config.scrollPixelsPerSecond * frameMillis / MILLIS_PER_SECOND
            val whole = floor(total)
            val step = if (whole > 0f) AutomationStep.Scroll(whole) else AutomationStep.Wait

            AutomationTick(clock = AutomationClock(runMillis = run, carry = total - whole), step = step)
        }

        else -> {
            val since = sinceFlipMillis + frameMillis
            val isFlip = since >= config.flipIntervalMillis

            AutomationTick(
                clock = AutomationClock(runMillis = run, sinceFlipMillis = if (isFlip) 0L else since),
                step = if (isFlip) AutomationStep.Flip else AutomationStep.Wait,
            )
        }
    }
}
