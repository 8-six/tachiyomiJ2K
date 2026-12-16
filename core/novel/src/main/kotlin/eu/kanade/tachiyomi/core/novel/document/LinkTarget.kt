package eu.kanade.tachiyomi.core.novel.document

sealed interface LinkTarget {
    data class Anchor(
        val id: String,
    ) : LinkTarget

    data class External(
        val url: String,
    ) : LinkTarget
}
