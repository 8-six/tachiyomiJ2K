package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.DocumentFlow
import eu.kanade.tachiyomi.core.novel.document.InlinePayload
import eu.kanade.tachiyomi.core.novel.document.StyleOrigin

/** Inline style over [start] until [end] of a block's text. [value] is the relative size or ruby annotation. */
data class NovelSpan(
    val start: Int,
    val end: Int,
    val style: NovelStyle,
    val value: String? = null,
    val payload: InlinePayload? = null,
    val origin: StyleOrigin = StyleOrigin.NATIVE,
    val flow: DocumentFlow? = null,
)
