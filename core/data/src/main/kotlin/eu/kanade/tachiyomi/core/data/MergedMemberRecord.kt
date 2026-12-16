package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

// Mirrors the J2K getChapterUpdates field name.
@Suppress("BooleanPropertyNaming")
data class MergedMemberRecord(
    val id: Long? = null,
    val memberKey: WorkKey,
    val priority: Int = 0,
    val isInfo: Boolean = false,
    val getChapterUpdates: Boolean = true,
    val title: String = "",
    val thumbnailUrl: String? = null,
    val kind: MediaKind? = null,
)
