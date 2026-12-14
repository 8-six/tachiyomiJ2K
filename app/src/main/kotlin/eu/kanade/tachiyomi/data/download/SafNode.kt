package eu.kanade.tachiyomi.data.download

internal data class SafNode(
    val id: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
)
