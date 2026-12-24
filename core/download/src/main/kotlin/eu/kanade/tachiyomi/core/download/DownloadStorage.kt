package eu.kanade.tachiyomi.core.download

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

@Suppress("ComplexInterface", "TooManyFunctions") // One function per file operation, on disk or in a picked folder.
interface DownloadStorage {
    fun exists(path: DownloadPath): Boolean

    fun isDirectory(path: DownloadPath): Boolean

    fun list(path: DownloadPath): List<StorageEntry>

    @Throws(IOException::class)
    fun readBytes(path: DownloadPath): ByteArray?

    @Throws(IOException::class)
    fun writeBytes(
        path: DownloadPath,
        bytes: ByteArray,
    )

    /** As [writeBytes], a piece at a time, for a file that would not fit the memory. */
    @Throws(IOException::class)
    fun writeStream(
        path: DownloadPath,
        write: (OutputStream) -> Unit,
    )

    /** What [read] makes of the file, a piece at a time, or null when there is no such file. */
    @Throws(IOException::class)
    fun <T> readStream(
        path: DownloadPath,
        read: (InputStream) -> T,
    ): T?

    /** Whether the folder itself answers. A card that was taken out reads as empty, which is not the same. */
    fun isReachable(): Boolean = true

    fun createDirectories(path: DownloadPath)

    fun delete(path: DownloadPath): Boolean

    @Throws(IOException::class)
    fun move(
        from: DownloadPath,
        to: DownloadPath,
    )

    fun availableBytes(path: DownloadPath): Long?
}
