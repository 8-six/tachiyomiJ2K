@file:Suppress("MissingUseCall") // Streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.InputStream

internal class DirectoryPages(
    directory: LocalFile,
) : ChapterPages {
    private val children: List<LocalFile> by lazy { directory.children() }

    override val names: List<String> by lazy {
        val images =
            children.filter { child -> !child.isDirectory && ImageFiles.isImage(child.name) { child.openStream() } }

        images.map { it.name }.sortedWith(NaturalIgnoreCase)
    }

    override fun open(name: String): InputStream? = openChild { child -> child.name == name }

    override fun openMetadata(fileName: String): InputStream? =
        openChild { child -> child.name.equals(fileName, ignoreCase = true) }

    override fun close() = Unit

    private fun openChild(matches: (LocalFile) -> Boolean): InputStream? =
        children.firstOrNull { !it.isDirectory && matches(it) }?.openStream()
}
