package eu.kanade.tachiyomi.domain.migration

data class MigrationOnlineChapter(
    val path: String,
    val title: String,
    val sourceOrder: Long,
    /** When the source published it, in epoch milliseconds, or 0. */
    val dateUpload: Long = 0,
    /** The number the source sent, if any. */
    val chapterNumber: Double? = null,
    val scanlator: String? = null,
    /** The JSON object the extension keeps with the chapter. */
    val memo: String = "{}",
)
