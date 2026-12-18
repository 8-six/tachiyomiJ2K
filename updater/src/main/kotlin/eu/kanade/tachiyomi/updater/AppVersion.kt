package eu.kanade.tachiyomi.updater

/** J2K's version comparison of release tags like `v1.2.3` and `v1.2.3-b1`. */
object AppVersion {
    private val notVersion = Regex("[^\\d.-]")

    /** Whether the release tagged [versionTag] is newer than [currentVersion]. A tag that isn't a version never is. */
    fun isNewer(
        versionTag: String,
        currentVersion: String,
    ): Boolean {
        val newParts = versionTag.replace(notVersion, "").split("-")
        val oldParts = currentVersion.replace(notVersion, "").split("-")
        val newSemVer = numbers(newParts.first())
        val oldSemVer = numbers(oldParts.first())

        if (newSemVer == null || oldSemVer == null) return false

        val firstDifference =
            oldSemVer.indices.firstOrNull { index ->
                newSemVer.getOrElse(index) { oldSemVer[index] } != oldSemVer[index]
            }

        return when {
            firstDifference != null -> newSemVer[firstDifference] > oldSemVer[firstDifference]

            // For extreme patch versions: 1.2.3.1 is newer than 1.2.3.
            newSemVer.size != oldSemVer.size -> newSemVer.size > oldSemVer.size

            else -> isNewerPreRelease(newPre = newParts.getOrNull(1), oldPre = oldParts.getOrNull(1))
        }
    }

    private fun numbers(version: String): List<Int>? =
        version.split(".").map { part -> part.toIntOrNull() ?: return null }

    private fun isNewerPreRelease(
        newPre: String?,
        oldPre: String?,
    ): Boolean {
        val newPreVersion = newPre?.let(::preNumber)
        val oldPreVersion = oldPre?.let(::preNumber)

        return when {
            // A stable build doesn't move to a beta of the same version.
            oldPreVersion == null -> false

            // A beta always moves to the stable build of its version.
            newPreVersion == null -> true

            else -> oldPreVersion < newPreVersion
        }
    }

    private fun preNumber(pre: String): Int? = pre.replace(notVersion, "").toIntOrNull()
}
