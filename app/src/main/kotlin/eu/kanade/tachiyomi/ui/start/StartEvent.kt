package eu.kanade.tachiyomi.ui.start

/** Everything the start screen can ask its ViewModel to do. */
sealed interface StartEvent {
    /** The user tapped [section]. */
    data class SectionClicked(
        val section: StartSection,
    ) : StartEvent
}
