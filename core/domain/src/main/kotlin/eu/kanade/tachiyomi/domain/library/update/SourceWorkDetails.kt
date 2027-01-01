package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.domain.library.UpdateStrategy

/**
 * What a source reports for one work during a library update; the work's custom info stays apart. [memo] is the JSON
 * object the extension keeps with the work, or null when it sent none.
 */
data class SourceWorkDetails(
    val title: String,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val status: Int = 0,
    val thumbnailUrl: String? = null,
    val memo: String? = null,
    val updateStrategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
)
