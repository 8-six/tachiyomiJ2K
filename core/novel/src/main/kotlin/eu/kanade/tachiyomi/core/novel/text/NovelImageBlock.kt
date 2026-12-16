package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.ComputedStyle
import eu.kanade.tachiyomi.core.novel.document.ResourceKey

/** An image. It stands for one character ([OBJECT]) in the chapter text. */
data class NovelImageBlock(
    override val start: Int,
    val resource: ResourceKey,
    val alt: String? = null,
    override val style: ComputedStyle = ComputedStyle(),
    override val semantic: List<BlockSemantic> = emptyList(),
) : NovelBlock {
    override val length: Int get() = 1

    companion object {
        const val OBJECT = '￼'
    }
}
