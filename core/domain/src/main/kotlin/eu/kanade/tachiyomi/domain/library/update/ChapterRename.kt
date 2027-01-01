package eu.kanade.tachiyomi.domain.library.update

/** A stored chapter whose name or group the source changed. */
data class ChapterRename(
    val path: String,
    val oldTitle: String,
    val oldScanlator: String?,
    val title: String,
    val scanlator: String?,
)
