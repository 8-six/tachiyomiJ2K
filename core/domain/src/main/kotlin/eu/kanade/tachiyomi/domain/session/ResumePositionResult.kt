package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.ReadingPosition

sealed interface ResumePositionResult {
    data class Ready(
        val position: ReadingPosition,
    ) : ResumePositionResult

    data class Failed(
        val failure: SessionFailure,
    ) : ResumePositionResult
}
