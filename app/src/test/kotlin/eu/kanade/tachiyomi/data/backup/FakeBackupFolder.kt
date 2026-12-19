package eu.kanade.tachiyomi.data.backup

import java.io.ByteArrayOutputStream
import java.io.OutputStream

/** A folder in memory: file name to its text, which a closed stream stores. */
class FakeBackupFolder : BackupFolder {
    val files = mutableMapOf<String, String>()

    override fun names(): List<String> = files.keys.toList()

    override fun delete(name: String) {
        files.remove(name)
    }

    override fun create(name: String): OutputStream {
        files[name] = ""

        return object : ByteArrayOutputStream() {
            override fun close() {
                super.close()
                files[name] = toString(Charsets.UTF_8)
            }
        }
    }
}
