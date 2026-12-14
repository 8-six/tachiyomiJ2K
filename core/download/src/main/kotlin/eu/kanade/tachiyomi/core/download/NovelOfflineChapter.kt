package eu.kanade.tachiyomi.core.download

data class NovelOfflineChapter(
    val document: NovelDocument,
    val resources: List<OfflineResource> = emptyList(),
)
