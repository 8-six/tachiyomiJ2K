package eu.kanade.tachiyomi.domain.session

sealed interface ChapterLoadResult<out T> {
    data class Loaded<T>(
        val content: T,
        val origin: ContentOrigin,
    ) : ChapterLoadResult<T>

    data class Failed(
        val failure: ChapterLoadFailure,
    ) : ChapterLoadResult<Nothing>
}
