package eu.kanade.tachiyomi.feature.reader.manga.state

/** What hands-free reading does on one display frame. */
sealed interface AutomationStep {
    /** Scrolls a long strip down by [pixels]. */
    data class Scroll(
        val pixels: Float,
    ) : AutomationStep

    /** Turns to the next page, or to the next chapter at the end of a long strip. */
    data object Flip : AutomationStep

    /** The configured duration ran out. */
    data object Stop : AutomationStep

    data object Wait : AutomationStep
}
