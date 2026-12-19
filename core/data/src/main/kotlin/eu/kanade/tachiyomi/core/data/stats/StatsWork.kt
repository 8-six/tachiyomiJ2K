package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.core.domain.MediaKind

/**
 * One library work as J2K's detailed statistics read it: the edited title and status, chapter counts, the time spent
 * reading it, when it was first read (null until a chapter is read), its genres, categories and tracker scores.
 */
data class StatsWork(
    val id: Long,
    val title: String,
    val sourceId: Long,
    val kind: MediaKind = MediaKind.MANGA,
    val status: Int = 0,
    val chapters: Int = 0,
    val readChapters: Int = 0,
    val readDuration: Long = 0L,
    val firstReadAt: Long? = null,
    val genres: List<String> = emptyList(),
    val categories: List<StatsCategory> = emptyList(),
    val tracks: List<StatsTrack> = emptyList(),
)
