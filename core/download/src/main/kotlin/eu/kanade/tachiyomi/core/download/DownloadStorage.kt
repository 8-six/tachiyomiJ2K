package eu.kanade.tachiyomi.core.download

import java.io.IOException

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

    fun createDirectories(path: DownloadPath)

    fun delete(path: DownloadPath): Boolean

    @Throws(IOException::class)
    fun move(
        from: DownloadPath,
        to: DownloadPath,
    )

    fun availableBytes(path: DownloadPath): Long?
}
