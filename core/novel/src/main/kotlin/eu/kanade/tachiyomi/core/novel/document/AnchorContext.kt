package eu.kanade.tachiyomi.core.novel.document

import kotlinx.serialization.Serializable

@Serializable
data class AnchorContext(
    val before: String,
    val after: String,
)
