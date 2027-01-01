package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.source.model.Page
import kotlinx.serialization.Serializable

/** A [Page] on disk with the index old extensions still read, which the page itself leaves out when serialized. */
@Serializable
internal data class StoredPage(
    val index: Int,
    val url: String,
    val imageUrl: String? = null,
    val musicKey: String? = null,
)
