package eu.kanade.tachiyomi.feature.reader.novel.state

/** One loaded chapter of the reader's window. Offsets into [text] are the UTF-16 offsets that progress stores. */
data class NovelChapterText(
    val path: String,
    val title: String,
    val text: String,
)
