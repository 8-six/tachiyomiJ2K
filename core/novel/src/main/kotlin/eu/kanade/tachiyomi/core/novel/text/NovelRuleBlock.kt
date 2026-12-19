package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.ComputedStyle

/** A horizontal rule or scene break. It stands for one character, as an image does. */
data class NovelRuleBlock(
    override val start: Int,
    override val style: ComputedStyle = ComputedStyle(),
    override val semantic: List<BlockSemantic> = emptyList(),
) : NovelBlock {
    override val length: Int get() = 1
}
