package eu.kanade.tachiyomi.core.track.bangumi

import kotlinx.serialization.Serializable

/** The community rating of a subject. */
@Serializable
data class SubjectRating(
    val score: Double? = null,
)
