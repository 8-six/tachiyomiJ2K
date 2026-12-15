package eu.kanade.tachiyomi.feature.reader.shared

sealed interface ChapterContentResult<out T> {
    data class Ready<T>(
        val content: T,
    ) : ChapterContentResult<T>

    data class Failed(
        val reason: ChapterContentFailure,
    ) : ChapterContentResult<Nothing>
}
