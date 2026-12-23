package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.domain.release.ReleaseForecast

/** A library work with its predicted releases. */
internal data class UpcomingForecast(
    val work: RecentsWork,
    val forecast: ReleaseForecast,
)
