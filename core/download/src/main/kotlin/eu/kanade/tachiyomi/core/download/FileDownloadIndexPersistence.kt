package eu.kanade.tachiyomi.core.download

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class FileDownloadIndexPersistence(
    private val file: File,
) : DownloadIndexPersistence {
    override fun load(): String? = if (file.isFile) file.readText(Charsets.UTF_8) else null

    override fun save(payload: String) {
        val absolute = file.absoluteFile
        val parent = absolute.parentFile

        ensureParent(parent)
        val temporary = File(parent, "${absolute.name}.tmp")

        try {
            temporary.writeText(payload, Charsets.UTF_8)

            try {
                Files.move(
                    temporary.toPath(),
                    absolute.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(), absolute.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (error: IOException) {
            temporary.delete()

            throw error
        }
    }

    private fun ensureParent(parent: File?) {
        if (parent == null || parent.isDirectory) return

        if (!parent.mkdirs() && !parent.isDirectory) {
            throw IOException("Cannot create index directory: ${parent.path}")
        }
    }
}
