package eu.kanade.tachiyomi.core.novel.document

/** A transient provider response. Only the provider can grant a local image or font URI. */
data class ChapterHtml(
    val html: String,
    val baseUrl: String? = null,
    val localResources: Set<String> = emptySet(),
)
