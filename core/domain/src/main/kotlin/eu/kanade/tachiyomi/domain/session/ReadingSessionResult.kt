package eu.kanade.tachiyomi.domain.session

sealed interface ReadingSessionResult {
    data class Ready(
        val session: ReadingSession,
    ) : ReadingSessionResult

    data class Failed(
        val failure: SessionFailure,
    ) : ReadingSessionResult
}
