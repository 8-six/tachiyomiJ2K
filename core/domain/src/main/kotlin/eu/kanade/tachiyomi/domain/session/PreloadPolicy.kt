package eu.kanade.tachiyomi.domain.session

data class PreloadPolicy(
    val triggerPercent: Int = DEFAULT_TRIGGER_PERCENT,
) {
    init {
        require(triggerPercent in 0..PERCENT_MAX) {
            "triggerPercent must be in 0..$PERCENT_MAX, was $triggerPercent"
        }
    }

    companion object {
        const val DEFAULT_TRIGGER_PERCENT = 80
        const val PERCENT_MAX = 100
    }
}
