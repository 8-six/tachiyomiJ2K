@file:Suppress("MissingUseCall") // Streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream

internal class DirectoryPages(
    directory: File,
) : ChapterPages {
    private val children: List<File> by lazy { directory.listInside() }

    override val names: List<String> by lazy {
        val images =
            children.filter { child -> !child.isDirectory && ImageFiles.isImage(child.name) { FileInputStream(child) } }

        images.map { it.name }.sortedWith(NaturalIgnoreCase)
    }

    override fun open(name: String): InputStream? = openChild { child -> child.name == name }

    override fun openMetadata(fileName: String): InputStream? =
        openChild { child -> child.name.equals(fileName, ignoreCase = true) }

    override fun close() = Unit

    private fun openChild(matches: (File) -> Boolean): InputStream? {
        val child = children.firstOrNull { it.isFile && matches(it) }

        return try {
            child?.let { FileInputStream(it) }
        } catch (_: IOException) {
            null
        }
    }
}
