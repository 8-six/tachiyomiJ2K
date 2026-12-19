package eu.kanade.tachiyomi.data.backup

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

/** J2K's default backup location is a file path; its `automatic/` folder, created on first use. */
internal class FileBackupFolder(
    private val folder: File,
) : BackupFolder {
    override fun names(): List<String> {
        val files = folder.listFiles() ?: return emptyList()

        return files
            .asSequence()
            .filter { file -> file.isFile }
            .map { file -> file.name }
            .toList()
    }

    override fun delete(name: String) {
        File(folder, name).delete()
    }

    override fun create(name: String): OutputStream {
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Cannot create the automatic backup folder")

        return FileOutputStream(File(folder, name))
    }
}
