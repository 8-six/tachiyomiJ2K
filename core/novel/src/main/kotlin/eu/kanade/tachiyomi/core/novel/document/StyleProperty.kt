package eu.kanade.tachiyomi.core.novel.document

import eu.kanade.tachiyomi.core.novel.text.NovelStyle

data class StyleProperty(
    val kind: NovelStyle,
    val ratio: Float? = null,
    val origin: StyleOrigin = StyleOrigin.NATIVE,
)
