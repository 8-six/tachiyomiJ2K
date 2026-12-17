package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.UpdateStrategy

internal data class UpdateWorkSeed(
    val path: String,
    val sourceId: Long = 1L,
    val title: String = path.removePrefix("/"),
    val customTitle: String? = null,
    val kind: MediaKind = MediaKind.MANGA,
    val status: Long = 1L,
    val readChapters: Int = 1,
    val unreadChapters: Int = 0,
    val strategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
    val categoryIds: List<Long> = emptyList(),
    val isFavorite: Boolean = true,
)
