package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.Locale

/**
 * Installed LNReader plugins on disk: dir/<id>/plugin.js, entry.json, meta.json, the icon
 * and the reader script. Writes are atomic per file and
 * the entry file is written last, so a plugin counts as installed only after every file is in place.
 */
@Suppress("TooManyFunctions") // One reader per stored file, plus the atomic write helpers.
class NovelPluginStore(
    private val dir: File,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun list(): List<InstalledNovelPlugin> {
        val files = dir.listFiles() ?: return emptyList()

        return files
            .asSequence()
            .filter { file -> file.isDirectory }
            .mapNotNull(::readPlugin)
            .sortedBy { plugin -> plugin.entry.name.lowercase(Locale.ROOT) }
            .toList()
    }

    fun code(id: String): String {
        val file = File(folder(id), CODE)

        if (!file.isFile) throw IOException("Novel plugin $id is not installed")

        if (file.length() > MAX_PLUGIN_BYTES) {
            throw IOException("Novel plugin $id is larger than $MAX_PLUGIN_BYTES bytes")
        }

        return file.readText()
    }

    fun save(
        entry: NovelPluginEntry,
        meta: NovelPluginMeta,
        code: String,
        icon: ByteArray? = null,
        readerScript: String? = null,
    ) {
        require(entry.id.isNotBlank()) { "Plugin id must not be blank" }
        require(code.isNotEmpty()) { "Plugin code must not be empty" }
        require(code.length <= MAX_PLUGIN_CHARS) { "Plugin code is too large" }

        if (icon != null && icon.size > MAX_ICON_BYTES) {
            throw IOException("Plugin icon is larger than $MAX_ICON_BYTES bytes")
        }

        require(readerScript == null || readerScript.length <= MAX_READER_SCRIPT_CHARS) {
            "Plugin reader script is too large"
        }

        val folder = folder(entry.id)

        if (!folder.mkdirs() && !folder.isDirectory) throw IOException("Could not create ${folder.path}")

        write(File(folder, CODE), code)
        write(File(folder, META), json.encodeToString(NovelPluginMeta.serializer(), meta))
        writeBytes(File(folder, ICON), icon)
        writeBytes(File(folder, READER_SCRIPT), readerScript?.toByteArray(Charsets.UTF_8))
        write(File(folder, ENTRY), json.encodeToString(NovelPluginEntry.serializer(), entry))
    }

    fun icon(id: String): ByteArray? {
        val file = File(folder(id), ICON)

        if (!file.isFile || file.length() > MAX_ICON_BYTES) return null

        return try {
            file.readBytes()
        } catch (_: IOException) {
            null
        }
    }

    /** The plugin's customJS, which the reader runs on each chapter's HTML; null when the plugin has none. */
    fun readerScript(id: String): String? {
        val file = File(folder(id), READER_SCRIPT)

        if (!file.isFile || file.length() > MAX_READER_SCRIPT_BYTES) return null

        return try {
            file.readText()
        } catch (_: IOException) {
            null
        }
    }

    /** Whether a reader script file is stored for the plugin, even one too large to read. */
    fun hasReaderScript(id: String): Boolean = File(folder(id), READER_SCRIPT).isFile

    /**
     * Stores [script] as the reader script of the installed plugin [id], leaving its other files as they are. Returns
     * false when the plugin is not installed.
     */
    fun saveReaderScript(
        id: String,
        script: String,
    ): Boolean {
        require(script.length <= MAX_READER_SCRIPT_CHARS) { "Plugin reader script is too large" }

        val folder = folder(id)

        if (!File(folder, ENTRY).isFile) return false

        writeAtomically(file = File(folder, READER_SCRIPT), bytes = script.toByteArray(Charsets.UTF_8))

        return true
    }

    fun remove(id: String) {
        val folder = folder(id)

        if (folder.exists() && !folder.deleteRecursively()) {
            throw IOException("Could not remove ${folder.path}")
        }
    }

    private fun readPlugin(folder: File): InstalledNovelPlugin? {
        val code = File(folder, CODE)
        val entryFile = File(folder, ENTRY)
        val metaFile = File(folder, META)
        val isComplete = code.isFile && entryFile.isFile && metaFile.isFile && code.length() <= MAX_PLUGIN_BYTES

        return if (isComplete) {
            try {
                val entry = json.decodeFromString(NovelPluginEntry.serializer(), entryFile.readText())
                val meta = json.decodeFromString(NovelPluginMeta.serializer(), metaFile.readText())
                val isCurrentFolder = entry.id.isNotBlank() && pluginFileName(entry.id) == folder.name

                if (isCurrentFolder) InstalledNovelPlugin(entry = entry, meta = meta) else null
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        } else {
            null
        }
    }

    private fun folder(id: String): File = File(dir, pluginFileName(id))

    private fun write(
        file: File,
        text: String,
    ) {
        writeBytes(file, text.toByteArray(Charsets.UTF_8))
    }

    private fun writeBytes(
        file: File,
        bytes: ByteArray?,
    ) {
        if (bytes == null) {
            ensureRemoved(file)
        } else {
            writeAtomically(file = file, bytes = bytes)
        }
    }

    private fun ensureRemoved(file: File) {
        if (file.exists() && !file.delete()) throw IOException("Could not remove ${file.path}")
    }

    private fun writeAtomically(
        file: File,
        bytes: ByteArray,
    ) {
        val tmp = File(file.parentFile, file.name + ".tmp")

        try {
            tmp.writeBytes(bytes)

            if (!tmp.renameTo(file)) throw IOException("Could not replace ${file.path}")
        } catch (e: IOException) {
            tmp.delete()

            throw e
        }
    }

    private companion object {
        const val CODE = "plugin.js"
        const val ENTRY = "entry.json"
        const val META = "meta.json"
        const val ICON = "icon"
        const val READER_SCRIPT = "reader.js"
        const val MAX_READER_SCRIPT_BYTES = 1L shl 20
        const val MAX_READER_SCRIPT_CHARS = 256 shl 10
        const val MAX_PLUGIN_BYTES = 8L shl 20
        const val MAX_PLUGIN_CHARS = 4 shl 20
        const val MAX_ICON_BYTES = 1 shl 20
    }
}
