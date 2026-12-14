package eu.kanade.tachiyomi.domain.session

sealed interface PreloadDecision {
    data class Preload(
        val chapterPath: String,
        val origin: ContentOrigin,
    ) : PreloadDecision

    data class Skip(
        val reason: PreloadSkipReason,
    ) : PreloadDecision
}
