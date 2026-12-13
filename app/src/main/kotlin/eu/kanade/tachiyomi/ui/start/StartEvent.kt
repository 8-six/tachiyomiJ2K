package eu.kanade.tachiyomi.ui.start

sealed interface StartEvent {
    data class SectionClicked(
        val section: StartSection,
    ) : StartEvent
}
