package eu.kanade.tachiyomi.feature.reader.shared

sealed interface ChapterContentResult<out T> {
    data class Ready<T>(
        val content: T,
    ) : ChapterContentResult<T>

    data class Failed(
        val reason: ChapterContentFailure,
        /** What a failing source said itself, to show under the message. */
        val detail: String? = null,
    ) : ChapterContentResult<Nothing>
}
