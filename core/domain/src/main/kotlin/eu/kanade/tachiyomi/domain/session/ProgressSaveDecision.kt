package eu.kanade.tachiyomi.domain.session

sealed interface ProgressSaveDecision {
    data class Save(
        val progress: ProgressSnapshot,
    ) : ProgressSaveDecision

    data class Skip(
        val reason: ProgressSkipReason,
    ) : ProgressSaveDecision

    data class Invalid(
        val failure: SessionFailure,
    ) : ProgressSaveDecision
}
