package eu.kanade.tachiyomi.domain.release

/** The releases expected for one work, soonest first. */
data class ReleaseForecast(
    val intervalDays: Int,
    val confidence: ReleaseConfidence,
    val releases: List<PredictedRelease>,
)
