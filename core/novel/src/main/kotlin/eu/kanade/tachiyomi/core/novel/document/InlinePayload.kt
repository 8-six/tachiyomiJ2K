package eu.kanade.tachiyomi.core.novel.document

sealed interface InlinePayload {
    data class Link(
        val target: LinkTarget,
    ) : InlinePayload

    data class Image(
        val key: ResourceKey,
        val alt: String?,
    ) : InlinePayload

    data class Ruby(
        val annotation: String,
    ) : InlinePayload

    data class Font(
        val key: ResourceKey,
    ) : InlinePayload
}
