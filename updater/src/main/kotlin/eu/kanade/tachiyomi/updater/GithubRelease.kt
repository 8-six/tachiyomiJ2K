package eu.kanade.tachiyomi.updater

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A GitHub release, as J2K's `GithubRelease` reads it from the releases API. */
@Serializable
data class GithubRelease(
    @SerialName("tag_name") val version: String,
    @SerialName("body") val info: String = "",
    @SerialName("html_url") val releaseLink: String,
    @SerialName("prerelease") val isPreRelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    val assets: List<Asset> = emptyList(),
) {
    /** Whether this is the rolling nightly release, see [NightlyUpdate]. */
    val isNightly: Boolean
        get() = version == NightlyUpdate.TAG

    /** The commit a nightly was built from. */
    val nightlyCommit: String?
        get() = NightlyUpdate.commitOf(assets.map { it.fileName })

    /** A file of a release. */
    @Serializable
    data class Asset(
        @SerialName("browser_download_url") val downloadLink: String,
        val name: String = "",
        val size: Long = 0L,
    ) {
        /** The file name, from the URL when GitHub left the name out. */
        val fileName: String
            get() = name.ifEmpty { downloadLink.substringAfterLast('/') }
    }
}
