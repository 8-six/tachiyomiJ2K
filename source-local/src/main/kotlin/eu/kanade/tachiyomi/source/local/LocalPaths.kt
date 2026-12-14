package eu.kanade.tachiyomi.source.local

import java.io.File
import java.io.IOException
import java.nio.file.Files

private val DRIVE_PREFIX = Regex("^[A-Za-z]:")

/** True when [name] is a relative path with no parent segment, so it cannot leave the directory it is joined to. */
internal fun isSafeRelativePath(name: String): Boolean =
    name.isNotEmpty() &&
        !name.startsWith('/') &&
        !name.startsWith('\\') &&
        '\u0000' !in name &&
        !DRIVE_PREFIX.containsMatchIn(name) &&
        name.split('/', '\\').none { it == ".." }

internal fun File.isInsideRoot(root: File): Boolean =
    try {
        canonicalFile.toPath().startsWith(root.canonicalFile.toPath())
    } catch (_: IOException) {
        false
    }

/** The file at [relative] under this root, or null when the path would leave the root, symlinks included. */
internal fun File.resolveInside(relative: String): File? =
    if (isSafeRelativePath(relative)) File(this, relative).takeIf { it.isInsideRoot(this) } else null

/** Children sorted by name, without symlinks that point outside [root]. */
internal fun File.listInside(root: File = this): List<File> {
    val children =
        listFiles().orEmpty().filter { child -> !Files.isSymbolicLink(child.toPath()) || child.isInsideRoot(root) }

    return children.sortedBy { it.name }
}
