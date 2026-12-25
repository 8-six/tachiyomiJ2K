package eu.kanade.tachiyomi.domain.browse.local

/**
 * A SAF tree document id split for display: "primary:Manga/Ongoing" is [path] "Manga/Ongoing" on the internal
 * volume, "1A2B-3C4D:Books" is [path] "Books" on the removable volume [volumeId]. An empty [path] is the volume root.
 */
data class SafTreeLabel(
    val volumeId: String,
    val path: String,
) {
    val isPrimary: Boolean
        get() = volumeId == PRIMARY_VOLUME

    /** The folder as a person reads it: its path, after the volume when that is not the internal one. */
    val displayName: String
        get() = listOf(volumeId.takeUnless { isPrimary }.orEmpty(), path).filter(String::isNotEmpty).joinToString("/")

    companion object {
        private const val PRIMARY_VOLUME = "primary"

        /** Null when [documentId] has no volume before its first ':'. */
        fun parse(documentId: String): SafTreeLabel? {
            val volume = documentId.substringBefore(':', missingDelimiterValue = "")

            if (volume.isBlank() || '/' in volume) return null

            return SafTreeLabel(volumeId = volume, path = documentId.substringAfter(':').trim('/'))
        }
    }
}
