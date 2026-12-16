package eu.kanade.tachiyomi.core.track.kitsu

import kotlinx.serialization.Serializable

/** The library entry Kitsu answers with after it was created or changed. */
@Serializable
internal data class KitsuEntryResponse(
    val data: Entry? = null,
) {
    @Serializable
    data class Entry(
        val id: Long,
        val attributes: Attributes? = null,
    )

    @Serializable
    data class Attributes(
        val startedAt: String? = null,
        val finishedAt: String? = null,
    )
}
