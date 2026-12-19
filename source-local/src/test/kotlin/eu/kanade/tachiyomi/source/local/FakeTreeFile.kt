package eu.kanade.tachiyomi.source.local

import java.io.File
import java.io.InputStream

/**
 * A picked folder backed by files staged on disk but read like a content provider: no [diskFile], streams only,
 * and archives copied through [cache] as the app's document tree does.
 */
class FakeTreeFile(
    val staged: File,
    private val cache: FakeTreeCache,
    private val path: String = staged.name,
) : LocalFile {
    override val name: String = staged.name

    override val isDirectory: Boolean
        get() = staged.isDirectory

    override val lastModified: Long
        get() = staged.lastModified()

    override val location: String
        get() = "content://fake/$path"

    override fun children(): List<LocalFile> =
        staged
            .listFiles()
            .orEmpty()
            .asSequence()
            .sortedBy { it.name }
            .map { child -> FakeTreeFile(staged = child, cache = cache, path = "$path/${child.name}") }
            .toList()

    override fun openStream(): InputStream? = staged.takeIf { it.isFile }?.inputStream()

    override fun asDiskFile(): File? = if (staged.isFile) cache.copy(this) else null
}
