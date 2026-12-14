package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.Serializable

/** An entry in a list (popular, latest, search). [path] is relative to the plugin's site unless absolute. */
@Serializable
data class NovelItem(
    val name: String = "",
    val path: String = "",
    val cover: String? = null,
)
