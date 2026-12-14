package eu.kanade.tachiyomi.core.download

sealed interface ChapterContentSource {
    data class Manga(
        val pages: List<RemoteFile>,
    ) : ChapterContentSource

    data class Novel(
        val document: RemoteFile,
        val resources: List<RemoteFile> = emptyList(),
    ) : ChapterContentSource
}
