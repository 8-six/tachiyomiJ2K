package eu.kanade.tachiyomi.feature.reader.novel.overlays

import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTocEntry
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTocTitle
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChapterItem

/** This chapter for the list both readers show. A name that only counts stays, with the chapter's heading under it. */
internal fun NovelTocEntry.toReaderItem(): ReaderChapterItem {
    val name = NovelTocTitle.resolve(this)

    return ReaderChapterItem(
        path = chapterPath,
        title = name.supporting ?: name.title,
        heading = name.title.takeIf { name.supporting != null },
        scanlator = scanlator,
        dateUpload = dateUpload,
        isRead = isRead,
        isBookmarked = isBookmarked,
        bookmarkColor = bookmarkColor,
    )
}
