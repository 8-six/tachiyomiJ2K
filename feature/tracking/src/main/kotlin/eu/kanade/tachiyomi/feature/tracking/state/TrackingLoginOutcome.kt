package eu.kanade.tachiyomi.feature.tracking.state

/** How a browser login the sheet started is going. */
data class TrackingLoginOutcome(
    val syncId: Int,
    val isFinishing: Boolean,
    val failure: TrackingMessage? = null,
)
