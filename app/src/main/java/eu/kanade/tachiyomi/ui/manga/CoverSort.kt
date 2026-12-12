package eu.kanade.tachiyomi.ui.manga

import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata.CoverCandidate

// 8SIX -->

/** How the cover picker orders the covers of each tracker. */
enum class CoverSort {
    /** Volumes by number, then seasons, then the rest; unnumbered ones after the numbered ones of their kind. */
    VOLUME,

    /** The wanted languages first, in their order, then the others by name; by volume within a language. */
    LANGUAGE,

    /** As the tracker lists them. */
    TRACKER,
    ;

    fun sort(
        covers: List<CoverCandidate>,
        languageOrder: List<String> = emptyList(),
    ): List<CoverCandidate> =
        when (this) {
            TRACKER -> covers
            VOLUME -> covers.sortedWith(byVolume)
            LANGUAGE -> {
                val wanted = languageOrder.map { it.lowercase() }
                covers.sortedWith(
                    compareBy<CoverCandidate> { cover ->
                        val language = cover.language?.lowercase()
                        wanted.indexOf(language).takeIf { it >= 0 } ?: (wanted.size + if (language == null) 1 else 0)
                    }.thenBy { it.language?.lowercase().orEmpty() }
                        .then(byVolume),
                )
            }
        }

    companion object {
        private fun kindRank(type: String?) =
            when (type) {
                "volume" -> 0
                "season" -> 1
                else -> 2
            }

        /** The first number in an index like "12", "12.5" or "Vol. 3", if there is one. */
        internal fun numberOf(index: String?): Double? = index?.let { Regex("""\d+(?:\.\d+)?""").find(it)?.value?.toDoubleOrNull() }

        private val byVolume: Comparator<CoverCandidate> =
            compareBy<CoverCandidate> { kindRank(it.type) }
                .thenBy { if (numberOf(it.index) == null) 1 else 0 }
                .thenBy { numberOf(it.index) ?: 0.0 }
    }
}
// 8SIX <--
