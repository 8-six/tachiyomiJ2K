package eu.kanade.tachiyomi.core.data.legacy

internal data class LegacyChapterReference(
    val work: LegacyWorkEntry,
    val chapterPath: String,
)
