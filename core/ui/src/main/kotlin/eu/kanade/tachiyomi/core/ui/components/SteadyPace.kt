package eu.kanade.tachiyomi.core.ui.components

import kotlin.math.abs
import kotlin.math.exp

/**
 * Turns progress that comes in steps, like the pages of a download, into one that keeps moving. [shown] follows what
 * was [reached] and, until the next step comes, goes on at the pace of the steps so far, but never as far as the next
 * one. It never goes back while the progress grows, and a progress that starts over is shown at once.
 */
internal class SteadyPace(
    start: Float,
) {
    var reached = start
        private set
    var shown = start
        private set

    private var speed = 0f
    private var step = 0f
    private var sinceStep = 0f

    // What was gained and how long it took, where old steps count less and less: pages that end together say the same
    // as pages that end one after another.
    private var gained = 0f
    private var spent = 0f

    /** Nothing moves until the next step. */
    val isSettled: Boolean
        get() = (reached >= 1f || ahead() >= step * REACH) && abs(goal() - shown) < CLOSE && abs(speed) < CLOSE

    /** Moves on by [seconds], with [progress] as it is now. */
    fun advance(
        seconds: Float,
        progress: Float,
    ) {
        sinceStep += seconds

        when {
            progress > reached -> take(progress)
            progress < reached -> startOver(progress)
        }

        move(seconds.coerceAtMost(LONGEST_FRAME))
    }

    fun startOver(progress: Float) {
        reached = progress
        shown = progress
        speed = 0f
        step = 0f
        sinceStep = 0f
        gained = 0f
        spent = 0f
    }

    private fun take(progress: Float) {
        // The first step may be the rest of one that began before this was on the screen: it says nothing of the pace.
        if (sinceStep > LONGEST_FRAME || spent > 0f) {
            // A download waits for its turn before the first page, which is not how long a page takes.
            val took = if (spent > 0f) sinceStep else sinceStep.coerceAtMost(MEMORY)
            val memory = exp(-took / MEMORY)

            step = progress - reached
            gained = gained * memory + step
            spent = spent * memory + took
        }

        reached = progress
        sinceStep = 0f
    }

    private fun ahead(): Float = if (spent > 0f) (gained / spent * sinceStep).coerceAtMost(step * REACH) else 0f

    private fun goal(): Float = (reached + ahead()).coerceAtMost(1f)

    // A spring without a bounce, solved for the time passed, so a slow frame lands where many quick ones would.
    private fun move(seconds: Float) {
        val stiffness = if (reached >= 1f) CLOSING else FOLLOWING
        val goal = goal()
        val distance = shown - goal
        val decay = exp(-stiffness * seconds)
        val push = (speed + stiffness * distance) * seconds
        val next = goal + (distance + push) * decay

        speed = ((speed - stiffness * push) * decay).coerceAtLeast(0f)
        shown = next.coerceAtLeast(shown).coerceAtMost(1f)
    }

    private companion object {
        // How much of a next step is shown before it comes.
        const val REACH = 0.9f

        const val FOLLOWING = 4f
        const val CLOSING = 12f

        const val CLOSE = 0.0005f
        const val MEMORY = 5f
        const val LONGEST_FRAME = 0.05f
    }
}
