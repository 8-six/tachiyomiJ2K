@file:Suppress("MissingUseCall") // The stream is returned to the caller, which closes it.

package eu.kanade.tachiyomi.source.local

import java.io.InputStream

internal class EpubPages(
    private val book: EpubBook,
) : ChapterPages {
    override val names: List<String> by lazy { book.imagePaths() }

    override val coverName: String?
        get() = book.metadata.coverPath ?: names.firstOrNull()

    override fun open(name: String): InputStream? = book.open(name)

    override fun close() {
        book.close()
    }
}
