package eu.kanade.tachiyomi.core.track.bangumi

import kotlinx.serialization.Serializable

/** The cover sizes of a subject; the search uses the common one. */
@Serializable
data class SubjectImages(
    val common: String? = null,
)
