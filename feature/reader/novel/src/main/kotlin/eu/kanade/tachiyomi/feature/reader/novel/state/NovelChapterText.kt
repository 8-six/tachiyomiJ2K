package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.document.ResourceKey

/**
 * One loaded chapter of the reader's window. Offsets into [text] are the UTF-16 offsets that progress stores. A
 * chapter parsed into a [document] has `text == document.text`, its images load from [imageSources], and
 * [imageSizes] holds the size of those whose file or HTML tells it.
 */
data class NovelChapterText(
    val path: String,
    val title: String,
    val text: String,
    val document: NovelChapterDocument? = null,
    val imageSources: Map<ResourceKey, String> = emptyMap(),
    val imageSizes: Map<ResourceKey, NovelImageSize> = emptyMap(),
)
