package eu.kanade.tachiyomi.novel.plugin

import eu.kanade.tachiyomi.novel.runtime.NovelPluginMeta
import kotlinx.serialization.json.Json
import java.io.File

// 8SIX -->

/** An installed LNReader plugin: its index entry, and the metadata read from its code when it was installed. */
data class InstalledNovelPlugin(
    val entry: NovelPluginEntry,
    val meta: NovelPluginMeta,
    /** A newer version in a repository, when there is one. */
    val update: NovelPluginEntry? = null,
) {
    val id: String get() = entry.id
    val hasUpdate: Boolean get() = update != null
}

/** Installed plugins on disk: `<dir>/<id>/plugin.js`, `entry.json` and `meta.json`. Writes are atomic per file. */
class NovelPluginStore(
    private val dir: File,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun folder(id: String) = File(dir, id.replace(Regex("[^A-Za-z0-9._-]"), "_"))

    fun list(): List<InstalledNovelPlugin> =
        dir
            .listFiles()
            .orEmpty()
            .filter(File::isDirectory)
            .mapNotNull { folder ->
                runCatching {
                    InstalledNovelPlugin(
                        json.decodeFromString(NovelPluginEntry.serializer(), File(folder, ENTRY).readText()),
                        json.decodeFromString(NovelPluginMeta.serializer(), File(folder, META).readText()),
                    )
                }.getOrNull()?.takeIf { File(folder, CODE).isFile }
            }.sortedBy { it.entry.name.lowercase() }

    fun code(id: String): String = File(folder(id), CODE).readText()

    fun iconFile(id: String) = File(folder(id), ICON)

    fun save(
        entry: NovelPluginEntry,
        meta: NovelPluginMeta,
        code: String,
    ) {
        val folder = folder(entry.id).apply { mkdirs() }
        write(File(folder, CODE), code)
        write(File(folder, META), json.encodeToString(NovelPluginMeta.serializer(), meta))
        // The entry goes last: a plugin counts as installed only once every file is in place
        write(File(folder, ENTRY), json.encodeToString(NovelPluginEntry.serializer(), entry))
    }

    fun remove(id: String) {
        folder(id).deleteRecursively()
    }

    private fun write(
        file: File,
        text: String,
    ) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    private companion object {
        const val CODE = "plugin.js"
        const val ENTRY = "entry.json"
        const val META = "meta.json"
        const val ICON = "icon.png"
    }
}
// 8SIX <--
