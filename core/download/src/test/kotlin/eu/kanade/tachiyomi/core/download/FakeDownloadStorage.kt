package eu.kanade.tachiyomi.core.download

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class FakeDownloadStorage(
    private val capacityBytes: Long? = null,
) : DownloadStorage {
    private val files = mutableMapOf<String, ByteArray>()
    private val directories = mutableSetOf("")

    var availableBytesValue: Long? = Long.MAX_VALUE
    var isFolderReachable = true
    var isNextWriteFailing: Boolean = false
    var isNextMoveFailing: Boolean = false
    var failMoveDestination: String? = null
    var afterMove: ((DownloadPath, DownloadPath) -> Unit)? = null

    @Synchronized fun snapshotFiles(): Map<String, ByteArray> = files.mapValues { (_, bytes) -> bytes.copyOf() }

    @Synchronized fun snapshotDirectories(): Set<String> = directories.toSet()

    @Synchronized override fun exists(path: DownloadPath): Boolean = path.value in files || path.value in directories

    @Synchronized override fun isDirectory(path: DownloadPath): Boolean = path.value in directories

    @Synchronized override fun list(path: DownloadPath): List<StorageEntry> {
        val prefix = if (path.segments.isEmpty()) "" else "${path.value}/"

        return buildList {
            for (entry in files.keys + directories) {
                if (entry.startsWith(prefix) && entry.length > prefix.length && '/' !in entry.removePrefix(prefix)) {
                    add(
                        StorageEntry(
                            name = entry.removePrefix(prefix),
                            isDirectory = entry in directories,
                            size = (files[entry]?.size ?: 0).toLong(),
                        ),
                    )
                }
            }
        }.sortedBy { entry -> entry.name }
    }

    @Synchronized override fun readBytes(path: DownloadPath): ByteArray? = files[path.value]?.copyOf()

    @Synchronized override fun writeBytes(
        path: DownloadPath,
        bytes: ByteArray,
    ) {
        if (isNextWriteFailing) {
            isNextWriteFailing = false

            throw IOException("No space left on device (simulated)")
        }

        val used = files.values.sumOf { file -> file.size.toLong() }
        val previous = files[path.value]?.size ?: 0

        if (capacityBytes != null && used - previous + bytes.size > capacityBytes) {
            throw IOException("No space left on device (simulated)")
        }

        createParentDirectories(path)
        files[path.value] = bytes.copyOf()
    }

    override fun writeStream(
        path: DownloadPath,
        write: (OutputStream) -> Unit,
    ) {
        writeBytes(path = path, bytes = ByteArrayOutputStream().also(write).toByteArray())
    }

    override fun <T> readStream(
        path: DownloadPath,
        read: (InputStream) -> T,
    ): T? = readBytes(path)?.run { inputStream().use(read) }

    @Synchronized override fun createDirectories(path: DownloadPath) {
        directories.add("")

        for (index in 1..path.segments.size) {
            directories.add(path.segments.take(index).joinToString("/"))
        }
    }

    @Synchronized override fun delete(path: DownloadPath): Boolean {
        val value = path.value
        val isExisting =
            value in files ||
                value in directories ||
                files.keys.any { key -> key.startsWith("$value/") } ||
                directories.any { dir -> dir.startsWith("$value/") }

        files.keys.removeAll { key -> key == value || key.startsWith("$value/") }
        directories.removeAll { dir -> dir == value || dir.startsWith("$value/") }

        return isExisting
    }

    override fun move(
        from: DownloadPath,
        to: DownloadPath,
    ) {
        val hook = synchronized(this) { moveLocked(from, to) }

        hook?.invoke(from, to)
    }

    private fun moveLocked(
        from: DownloadPath,
        to: DownloadPath,
    ): ((DownloadPath, DownloadPath) -> Unit)? {
        if (isNextMoveFailing) {
            isNextMoveFailing = false
            failMove()
        }

        val source = from.value
        val target = to.value

        if (failMoveDestination == target) {
            failMove()
        }

        if (source !in files && source !in directories) {
            failMissing(source)
        }

        createParentDirectories(to)

        if (source in files) {
            val bytes = files.remove(source)

            if (bytes == null) {
                failMissing(source)
            }

            files[target] = bytes

            return afterMove
        }

        val movedFiles =
            files.keys.filter { key -> key.startsWith("$source/") }.associateWith { key -> files.getValue(key) }

        for ((key, bytes) in movedFiles) {
            files.remove(key)
            files[target + key.removePrefix(source)] = bytes
        }

        val movedDirs = directories.filter { dir -> dir == source || dir.startsWith("$source/") }

        for (dir in movedDirs) {
            directories.remove(dir)
            directories.add(target + dir.removePrefix(source))
        }

        return afterMove
    }

    override fun isReachable(): Boolean = isFolderReachable

    @Synchronized override fun availableBytes(path: DownloadPath): Long? = availableBytesValue

    private fun failMove(): Nothing = throw IOException("Simulated move failure")

    private fun failMissing(path: String): Nothing = throw IOException("No such file or directory: $path")

    private fun createParentDirectories(path: DownloadPath) {
        if (path.segments.size <= 1) return
        createDirectories(DownloadPath(path.segments.dropLast(1)))
    }
}
