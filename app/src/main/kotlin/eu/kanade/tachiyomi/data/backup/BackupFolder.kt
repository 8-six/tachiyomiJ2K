package eu.kanade.tachiyomi.data.backup

import java.io.OutputStream

/** The `automatic/` folder of the backup location, by file name. */
interface BackupFolder {
    fun names(): List<String>

    fun delete(name: String)

    fun create(name: String): OutputStream
}
