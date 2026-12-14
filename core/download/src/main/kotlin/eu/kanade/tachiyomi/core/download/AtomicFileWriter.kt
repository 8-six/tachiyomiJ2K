package eu.kanade.tachiyomi.core.download

import java.io.IOException

class AtomicFileWriter(
    private val storage: DownloadStorage,
) {
    @Throws(IOException::class)
    fun write(
        target: DownloadPath,
        bytes: ByteArray,
    ) {
        val name = requireNotNull(target.name) { "cannot write to root path" }
        val temporary = target.sibling("$name.tmp")

        try {
            storage.writeBytes(temporary, bytes)
            storage.move(from = temporary, to = target)
        } catch (error: IOException) {
            storage.delete(temporary)

            throw error
        }
    }
}
