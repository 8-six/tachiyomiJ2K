@file:Suppress("DEPRECATION") // chapter_number and scanlator are deprecated in the ABI but still read by the host.

package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.SChapter

internal const val COMIC_INFO_FILE = "ComicInfo.xml"

internal data class ComicInfo(
    val title: String?,
    val number: Float?,
    val scanlator: String?,
)

internal fun SChapter.applyComicInfo(info: ComicInfo) {
    info.title?.let { name = it }
    info.number?.let { chapter_number = it }
    info.scanlator?.let { scanlator = it }
}
