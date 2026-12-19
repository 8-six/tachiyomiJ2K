package eu.kanade.tachiyomi.core.novel.document

data class ChapterLoadOptions(
    val purpose: ChapterLoadPurpose = ChapterLoadPurpose.READ,
    val inputRevision: String? = null,
)
