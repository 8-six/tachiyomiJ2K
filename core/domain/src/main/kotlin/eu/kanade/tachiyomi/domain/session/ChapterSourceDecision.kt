package eu.kanade.tachiyomi.domain.session

sealed interface ChapterSourceDecision {
    data class Selected(
        val origin: ContentOrigin,
    ) : ChapterSourceDecision

    data class Failed(
        val failure: ChapterLoadFailure,
    ) : ChapterSourceDecision
}
