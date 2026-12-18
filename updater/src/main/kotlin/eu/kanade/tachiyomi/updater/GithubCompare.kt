package eu.kanade.tachiyomi.updater

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** GitHub's comparison of two commits: what the newer one has that the older one doesn't, oldest first. */
@Serializable
data class GithubCompare(
    val status: String,
    @SerialName("ahead_by") val aheadBy: Int = 0,
    val commits: List<Commit> = emptyList(),
) {
    /** One commit of a comparison. */
    @Serializable
    data class Commit(
        val sha: String,
        val commit: Details,
    )

    /** The part of a commit that holds its message. */
    @Serializable
    data class Details(
        val message: String,
    )
}
