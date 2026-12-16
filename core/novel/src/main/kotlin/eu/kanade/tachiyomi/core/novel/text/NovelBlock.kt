package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.ComputedStyle
import eu.kanade.tachiyomi.core.novel.document.TextRange

sealed interface NovelBlock {
    val start: Int
    val length: Int
    val end: Int get() = start + length
    val range: TextRange get() = TextRange(start, end)
    val id: Int get() = start
    val style: ComputedStyle
    val semantic: List<BlockSemantic>
}
