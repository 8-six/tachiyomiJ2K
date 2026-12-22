package eu.kanade.tachiyomi.updater

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Nightly builds all live in one rolling GitHub release called [TAG] that is replaced by every build.
 * J2K's is called `nightly` and lives in the same repository, so Tachi's has its own tag (ADR 0015). Its files are
 * named `tachi-nightly-<yyyymmdd>-<commit>-<abi>.apk` (J2K: `tachiyomij2k-<abi>-nightly-<yyyymmdd>-<commit>.apk`),
 * so the commit a nightly was built from is in the name.
 */
object NightlyUpdate {
    const val TAG = "tachi-nightly"

    private const val SHORT_SHA = 7

    private val commitInAssetName = Regex("""nightly-\d{8}-([0-9a-f]{7,40})""")
    private val buildTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm'Z'")

    /** The commit a nightly release was built from, read from the names of its files. */
    fun commitOf(assetNames: List<String>): String? =
        assetNames.firstNotNullOfOrNull { name -> commitInAssetName.find(name)?.run { groupValues[1] } }

    /**
     * Whether a published nightly should replace the installed build: it was built from another commit and
     * published after the installed build was made. The second part keeps a newer local build from being "updated"
     * back.
     */
    fun isNewer(
        releaseCommit: String?,
        releasePublishedAt: String?,
        installedCommit: String,
        installedBuildTime: String,
    ): Boolean {
        // Short commits can be shown at different lengths.
        val isSameCommit =
            releaseCommit != null &&
                installedCommit.isNotBlank() &&
                (releaseCommit.startsWith(installedCommit) || installedCommit.startsWith(releaseCommit))

        if (isSameCommit) return false

        val published = releasePublishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
        val built =
            runCatching {
                LocalDateTime.parse(installedBuildTime, buildTimeFormat).toInstant(ZoneOffset.UTC)
            }.getOrNull()

        return if (published != null && built != null) {
            published.isAfter(built)
        } else {
            // Without both times the commit is all there is to go by.
            releaseCommit != null
        }
    }

    /**
     * Release notes listing what a nightly adds to the installed build: the subject line of each commit, newest
     * first. Null unless the nightly is strictly ahead of the installed build.
     */
    fun changesNotes(compare: GithubCompare): String? {
        if (compare.status != "ahead" || compare.commits.isEmpty()) return null
        val more = compare.aheadBy - compare.commits.size

        return buildString {
            append("### Changes since your build (").append(compare.aheadBy).append(")\n\n")
            compare.commits.asReversed().forEach { commit ->
                val subject =
                    commit.commit.message
                        .lineSequence()
                        .first()
                        .trim()

                append("- ")
                    .append(subject)
                    .append(" (")
                    .append(commit.sha.take(SHORT_SHA))
                    .append(")\n")
            }

            if (more > 0) append("- … and ").append(more).append(" more\n")
        }
    }
}
