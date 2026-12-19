package eu.kanade.tachiyomi.core.novel.document

data class InlineRun(
    val range: TextRange,
    val style: ComputedStyle,
    val payload: InlinePayload? = null,
)
