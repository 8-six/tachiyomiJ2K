package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Keeps one line per key, `versionCode TAB pkgName`. A write goes to a temporary file that replaces [file] in one
 * move, so a crash leaves the old content. At most [MAX_KEYS] keys are kept, the last ones in iteration order, so
 * the file cannot grow without bound.
 */
class FileNotifiedUpdatesStore(
    private val file: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : NotifiedUpdatesStore {
    override suspend fun read(): Set<ExtensionUpdateCheckKey> =
        withContext(ioDispatcher) {
            try {
                file.useLines { lines -> lines.mapNotNullTo(linkedSetOf(), ::parseKey) }
            } catch (_: IOException) {
                emptySet()
            }
        }

    override suspend fun write(keys: Set<ExtensionUpdateCheckKey>) {
        withContext(ioDispatcher) {
            val temporary = file.resolveSibling("${file.name}.tmp")

            temporary
                .writeText(keys.toList().takeLast(MAX_KEYS).joinToString("\n") { "${it.versionCode}\t${it.pkgName}" })
            Files.move(
                temporary.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        }
    }

    private fun parseKey(line: String): ExtensionUpdateCheckKey? {
        val parts = line.split('\t', limit = 2)
        val versionCode = parts.first().toLongOrNull()
        val pkgName = parts.getOrNull(1)?.takeIf { it.isNotEmpty() }

        return if (versionCode == null || pkgName == null) null else ExtensionUpdateCheckKey(pkgName, versionCode)
    }

    companion object {
        const val MAX_KEYS = 500
    }
}
