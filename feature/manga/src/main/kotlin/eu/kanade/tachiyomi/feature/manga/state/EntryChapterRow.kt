package eu.kanade.tachiyomi.feature.manga.state

data class EntryChapterRow(
    val path: String,
    val title: String,
    val isRead: Boolean,
    val position: Long,
)
