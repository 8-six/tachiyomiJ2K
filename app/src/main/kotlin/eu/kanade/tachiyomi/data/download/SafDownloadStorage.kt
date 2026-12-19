package eu.kanade.tachiyomi.data.download

import android.content.ContentResolver
import android.net.Uri
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.StorageEntry
import java.io.FileNotFoundException
import java.io.IOException

/**
 * [DownloadStorage] on a folder the user picked through the Storage Access Framework. [tree] is a tree URI with a
 * persisted read and write grant.
 */
class SafDownloadStorage(
    private val resolver: ContentResolver,
    val tree: Uri,
) : DownloadStorage {
    private val documents = SafTree(resolver, tree)

    override fun exists(path: DownloadPath): Boolean = documents.find(path) != null

    override fun isDirectory(path: DownloadPath): Boolean = documents.find(path)?.isDirectory == true

    override fun list(path: DownloadPath): List<StorageEntry> {
        val directory = documents.find(path)?.takeIf { it.isDirectory } ?: return emptyList()

        return documents
            .children(directory.id)
            .map { StorageEntry(name = it.name, isDirectory = it.isDirectory, size = it.size) }
            .sortedBy { it.name }
    }

    override fun readBytes(path: DownloadPath): ByteArray? {
        val file = documents.find(path)?.takeUnless { it.isDirectory } ?: return null

        return resolver.openInputStream(documents.uriOf(file.id))?.use { it.readBytes() }
            ?: throw IOException("Cannot open ${path.value}")
    }

    override fun writeBytes(
        path: DownloadPath,
        bytes: ByteArray,
    ) {
        val name = checkNotNull(path.name) { "Cannot write to the root" }
        val parent = documents.directoryId(path.parent())
        val existing = documents.children(parent).firstOrNull { it.name == name }
        val id = existing?.id ?: documents.create(parentId = parent, mime = BINARY_MIME, name = name)

        // "wt" truncates; plain "w" leaves old bytes past the new end on some providers.
        resolver.openOutputStream(documents.uriOf(id), "wt")?.use { it.write(bytes) }
            ?: throw IOException("Cannot write ${path.value}")
    }

    override fun createDirectories(path: DownloadPath) {
        documents.directoryId(path)
    }

    override fun delete(path: DownloadPath): Boolean {
        val document = documents.find(path) ?: return false

        return try {
            documents.delete(document.id)
        } catch (e: FileNotFoundException) {
            throw IOException("Cannot delete ${path.value}", e)
        }
    }

    override fun move(
        from: DownloadPath,
        to: DownloadPath,
    ) {
        val source = documents.find(from) ?: throw IOException("Missing ${from.value}")
        val targetName = checkNotNull(to.name) { "Cannot move to the root" }
        val sourceParent = documents.directoryId(from.parent())
        val targetParent = documents.directoryId(to.parent())

        documents.children(targetParent).firstOrNull { it.name == targetName }?.let { documents.delete(it.id) }

        val moved =
            if (sourceParent == targetParent) {
                documents.uriOf(source.id)
            } else {
                documents.moveTo(node = source, sourceParentId = sourceParent, targetParentId = targetParent)
            }

        if (from.name != targetName) documents.rename(moved, targetName)
    }

    /** SAF gives no free-space query for a tree, so the caller cannot check space before a download. */
    override fun availableBytes(path: DownloadPath): Long? = null

    private fun DownloadPath.parent() = DownloadPath(segments.dropLast(1))

    private companion object {
        const val BINARY_MIME = "application/octet-stream"
    }
}
