package eu.kanade.tachiyomi.domain.session

data class ProgressSavePolicy(
    val debounceMillis: Long = DEFAULT_DEBOUNCE_MILLIS,
    val minimumPositionDelta: Long = DEFAULT_POSITION_DELTA,
) {
    init {
        require(debounceMillis >= 0) { "debounceMillis must be >= 0, was $debounceMillis" }
        require(minimumPositionDelta >= 0) {
            "minimumPositionDelta must be >= 0, was $minimumPositionDelta"
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MILLIS = 1_000L
        const val DEFAULT_POSITION_DELTA = 2L
    }
}
