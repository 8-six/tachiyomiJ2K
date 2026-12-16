package eu.kanade.tachiyomi.ui.main

sealed interface MainBackDecision {
    data class GoTo(
        val destination: MainDestination,
    ) : MainBackDecision

    data object Exit : MainBackDecision
}
