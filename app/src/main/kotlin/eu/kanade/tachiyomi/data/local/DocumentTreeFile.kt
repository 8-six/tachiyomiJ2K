package eu.kanade.tachiyomi.data.local

import eu.kanade.tachiyomi.source.local.LocalFile
import java.io.File
import java.io.InputStream

/** A file of a picked folder as the local source reads it. Archives are copied to the cache to open them. */
internal class DocumentTreeFile(
    private val tree: DocumentTree,
    private val entry: DocumentEntry,
) : LocalFile {
    override val name: String
        get() = entry.name

    override val isDirectory: Boolean
        get() = entry.isDirectory

    override val lastModified: Long
        get() = entry.lastModified

    override val location: String
        get() = tree.uri(entry.documentId).toString()

    override fun children(): List<LocalFile> =
        if (entry.isDirectory) tree.children(entry.documentId).map { DocumentTreeFile(tree, it) } else emptyList()

    @Suppress("MissingUseCall") // The caller owns and closes the stream.
    override fun openStream(): InputStream? = if (entry.isDirectory) null else tree.open(entry.documentId)

    override fun asDiskFile(): File? = if (entry.isDirectory) null else tree.copy(entry)
}
