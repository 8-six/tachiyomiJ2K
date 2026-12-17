package eu.kanade.tachiyomi.core.download

data class DownloadPath(
    val segments: List<String>,
) {
    init {
        for (segment in segments) {
            require(isValidSegment(segment)) { "invalid path segment: '$segment'" }
        }
    }

    val value: String
        get() = segments.joinToString("/")

    val name: String?
        get() = segments.lastOrNull()

    companion object {
        val ROOT: DownloadPath = DownloadPath(emptyList())

        private fun isValidSegment(segment: String): Boolean =
            segment.isNotEmpty() &&
                segment != "." &&
                segment != ".." &&
                segment.none { it == '/' || it == '\\' || it == '\u0000' }
    }
}

fun DownloadPath.child(segment: String): DownloadPath = DownloadPath(segments + segment)

fun DownloadPath.sibling(name: String): DownloadPath {
    require(segments.isNotEmpty()) { "root path has no sibling" }

    return DownloadPath(segments.dropLast(1) + name)
}

/** True when this path is [folder] or lies below it. */
fun DownloadPath.isInside(folder: DownloadPath): Boolean =
    segments.size >= folder.segments.size && segments.take(folder.segments.size) == folder.segments
