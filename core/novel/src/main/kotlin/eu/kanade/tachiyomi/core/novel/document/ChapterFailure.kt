package eu.kanade.tachiyomi.core.novel.document

data class ChapterFailure(
    val kind: ChapterFailureKind,
    val cause: Exception? = null,
)
