@file:Suppress("MissingUseCall") // Archives and streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.Closeable
import java.io.InputStream

/**
 * Normalized names and raw entry streams of an EPUB archive. The archive does not bound stream sizes; callers
 * apply byte bounds, for example [EpubBook.open].
 */
internal sealed interface EpubArchive : Closeable {
    /** Normalized names of the files stored in the archive. */
    val names: Set<String>

    /** A raw stream of the file at [name], or null when it is missing. */
    fun open(name: String): InputStream?
}
