package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The covers under the full cover, one of which can be made the work's cover right there. */
@Immutable
data class EntryCoverOffers(
    /** What the trackers have, by volume; empty until they answered. */
    val covers: List<EntryCoverChoice> = emptyList(),
    /** The cover on its way, marked in the strip. */
    val loadingUrl: String? = null,
    /** The offered cover the work has now, as far as this page knows. */
    val pickedUrl: String? = null,
    val problem: CoverProblem? = null,
)
