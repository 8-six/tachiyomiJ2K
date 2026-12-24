package eu.kanade.tachiyomi.core.download

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Suppress("TooManyFunctions") // One function per operation of DownloadStorage.
class FileDownloadStorage(
    private val root: File,
) : DownloadStorage {
    override fun exists(path: DownloadPath): Boolean = resolve(path).exists()

    override fun isDirectory(path: DownloadPath): Boolean = resolve(path).isDirectory

    override fun list(path: DownloadPath): List<StorageEntry> {
        val directory = resolve(path)

        if (!directory.isDirectory) return emptyList()

        return directory
            .listFiles()
            ?.asSequence()
            .orEmpty()
            .map { file -> StorageEntry(name = file.name, isDirectory = file.isDirectory, size = file.length()) }
            .sortedBy { entry -> entry.name }
            .toList()
    }

    override fun readBytes(path: DownloadPath): ByteArray? {
        val file = resolve(path)

        if (!file.isFile) return null

        return file.readBytes()
    }

    override fun writeBytes(
        path: DownloadPath,
        bytes: ByteArray,
    ) {
        val file = resolve(path)

        ensureParent(file)
        FileOutputStream(file).use { output -> output.write(bytes) }
    }

    override fun writeStream(
        path: DownloadPath,
        write: (OutputStream) -> Unit,
    ) {
        val file = resolve(path)

        ensureParent(file)
        FileOutputStream(file).buffered().use(write)
    }

    override fun <T> readStream(
        path: DownloadPath,
        read: (InputStream) -> T,
    ): T? {
        val file = resolve(path)

        return if (file.isFile) file.inputStream().use(read) else null
    }

    override fun createDirectories(path: DownloadPath) {
        val directory = resolve(path)

        if (directory.isDirectory) return

        if (!directory.mkdirs() && !directory.isDirectory) {
            throw IOException("Cannot create directory: ${directory.path}")
        }
    }

    override fun delete(path: DownloadPath): Boolean {
        val file = resolve(path)

        if (!file.exists()) return false

        val isDeleted = file.deleteRecursively()

        return isDeleted || !file.exists()
    }

    override fun move(
        from: DownloadPath,
        to: DownloadPath,
    ) {
        val source = resolve(from)
        val target = resolve(to)

        ensureParent(target)
        val sourcePath = source.toPath()
        val targetPath = target.toPath()

        try {
            Files.move(
                sourcePath,
                targetPath,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    override fun availableBytes(path: DownloadPath): Long {
        var candidate: File? = resolve(path)

        while (candidate != null && !candidate.exists()) {
            candidate = candidate.parentFile
        }

        return candidate?.usableSpace ?: 0L
    }

    private fun resolve(path: DownloadPath): File = File(root, path.value)

    private fun ensureParent(file: File) {
        val parent = file.absoluteFile.parentFile ?: return

        if (parent.isDirectory) return

        if (!parent.mkdirs() && !parent.isDirectory) {
            throw IOException("Cannot create directory: ${parent.path}")
        }
    }
}
