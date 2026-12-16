package eu.kanade.tachiyomi.core.track.kitsu

import kotlinx.serialization.Serializable

/** The search key Kitsu hands out for its Algolia media index. */
@Serializable
internal data class KitsuAlgoliaKeyResponse(
    val media: Media,
) {
    @Serializable
    data class Media(
        val key: String,
    ) {
        /** The key is not printed. */
        override fun toString(): String = "Media"
    }
}
