@file:Suppress("MissingUseCall") // The stream is returned to the caller, which closes it.

package eu.kanade.tachiyomi.source.local

import java.io.File
import java.io.FileInputStream

/** A file under a folder on disk. Children are kept inside [root], so a symlink cannot leave it. */
internal class DiskFile(
    val file: File,
    private val root: File = file,
) : LocalFile {
    override val name: String
        get() = file.name

    override val isDirectory: Boolean
        get() = file.isDirectory

    override val lastModified: Long
        get() = file.lastModified()

    override val location: String
        get() = file.absolutePath

    override val diskFile: File
        get() = file

    override fun children(): List<LocalFile> = file.listInside(root).map { DiskFile(file = it, root = root) }

    override fun child(name: String): LocalFile? =
        file
            .resolveInside(name)
            ?.takeIf { it.exists() && it.isInsideRoot(root) }
            ?.let { DiskFile(file = it, root = root) }

    override fun openStream() = orNullOnBadFile { FileInputStream(file) }

    // Equal by path: a chapter ref built from a File in a test or the host equals the one the source resolves.
    override fun equals(other: Any?): Boolean = other is DiskFile && other.file == file

    override fun hashCode(): Int = file.hashCode()

    override fun toString(): String = "DiskFile($file)"
}
