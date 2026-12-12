package eu.kanade.tachiyomi.data.updater

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// 8SIX -->

/** GitHub's comparison of two commits: what the newer one has that the older one doesn't, oldest first. */
@Serializable
data class GithubCompare(
    val status: String,
    @SerialName("ahead_by") val aheadBy: Int = 0,
    val commits: List<Commit> = emptyList(),
) {
    @Serializable
    data class Commit(
        val sha: String,
        val commit: Details,
    )

    @Serializable
    data class Details(
        val message: String,
    )
}
// 8SIX <--
