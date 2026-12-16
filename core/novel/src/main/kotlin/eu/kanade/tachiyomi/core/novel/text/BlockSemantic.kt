package eu.kanade.tachiyomi.core.novel.text

data class BlockSemantic(
    val tag: String,
    val marker: String? = null,
    val level: Int = 0,
    val ordinal: Int? = null,
    val markerType: String? = null,
)
