package eu.kanade.tachiyomi.domain.migration

data class MigrationTracking(
    val syncId: Int,
    val libraryId: Long,
    val mediaId: Long,
    val trackingUrl: String = "",
    val title: String = "",
    val lastChapterRead: Float = 0f,
    val totalChapters: Int = 0,
    val score: Float = 0f,
    val status: Int = 0,
    val startedReadingDate: Long = 0,
    val finishedReadingDate: Long = 0,
    val isPrivate: Boolean = false,
)
