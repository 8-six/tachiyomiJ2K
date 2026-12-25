package eu.kanade.tachiyomi.data.download

import android.content.ContentResolver
import android.net.Uri
import android.system.ErrnoException
import android.system.Os
import android.util.Log
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.StorageEntry
import java.io.FileDescriptor
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * [DownloadStorage] on a folder the user picked through the Storage Access Framework. [tree] is a tree URI with a
 * persisted read and write grant.
 */
@Suppress("TooManyFunctions") // One function per operation of DownloadStorage.
class SafDownloadStorage(
    private val resolver: ContentResolver,
    val tree: Uri,
    private val freeBytesOf: (FileDescriptor) -> Long? = ::freeBytesOf,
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

        return openInput(file)?.use { it.readBytes() }
            ?: throw IOException("Cannot open ${path.value}")
    }

    override fun writeBytes(
        path: DownloadPath,
        bytes: ByteArray,
    ) {
        writeStream(path) { output -> output.write(bytes) }
    }

    override fun <T> readStream(
        path: DownloadPath,
        read: (InputStream) -> T,
    ): T? {
        val file = documents.find(path)?.takeUnless { it.isDirectory } ?: return null

        return openInput(file).use { input ->
            read(input ?: throw IOException("Cannot open ${path.value}"))
        }
    }

    override fun writeStream(
        path: DownloadPath,
        write: (OutputStream) -> Unit,
    ) {
        val name = checkNotNull(path.name) { "Cannot write to the root" }
        val parent = documents.directoryId(path.parent())
        val existing = documents.children(parent).firstOrNull { it.name == name }
        val id = existing?.id ?: documents.create(parentId = parent, mime = BINARY_MIME, name = name)

        // "wt" truncates; plain "w" leaves old bytes past the new end on some providers.
        openOutput(id).use { output ->
            if (output == null) throw IOException("Cannot write ${path.value}")

            output.buffered().use(write)
        }
    }

    override fun isReachable(): Boolean = documents.isReachable()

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

    /**
     * The free space of the disk behind the folder. SAF has no query for it, but the system's provider opens the folder
     * itself, and its file system answers. Null for a provider that does not, such as a cloud's.
     */
    override fun availableBytes(path: DownloadPath): Long? =
        try {
            fromProvider {
                resolver
                    .openFileDescriptor(documents.uriOf(documents.rootId), "r")
                    ?.use { folder -> freeBytesOf(folder.fileDescriptor) }
            }
        } catch (error: IOException) {
            Log.d("TachiDownload", "The download folder does not tell its free space", error)

            null
        }

    @Suppress("MissingUseCall") // The callers close it.
    private fun openInput(file: SafNode): InputStream? =
        fromProvider { resolver.openInputStream(documents.uriOf(file.id)) }

    @Suppress("MissingUseCall") // The caller closes it.
    private fun openOutput(id: String): OutputStream? =
        fromProvider { resolver.openOutputStream(documents.uriOf(id), "wt") }

    private fun DownloadPath.parent() = DownloadPath(segments.dropLast(1))

    private companion object {
        const val BINARY_MIME = "application/octet-stream"
    }
}

// A file system that is not a disk counts no blocks at all, which is not the same as being full.
private fun freeBytesOf(folder: FileDescriptor): Long? =
    try {
        val disk = Os.fstatvfs(folder)

        (disk.f_bavail * disk.f_frsize).takeIf { disk.f_blocks > 0L }
    } catch (error: ErrnoException) {
        throw IOException("Cannot read the free space of the download folder", error)
    }
