package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.io.IOException

/**
 * Persistent per-plugin storage in small JSON files under [dir]. The in-memory copy is loaded once per plugin and
 * every mutation replaces the file atomically. Corrupt files are treated as empty, as the data is plugin cache or
 * login state that the plugin can rebuild.
 */
@Suppress("TooManyFunctions") // NovelPluginStorage API and its JSON persistence share one lock and directory.
class FileNovelPluginStorage(
    private val dir: File,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) : NovelPluginStorage {
    private val lock = Any()
    private val loaded = mutableMapOf<String, MutableMap<String, Stored>>()

    override fun get(
        pluginId: String,
        key: String,
    ): String? {
        if (NovelPluginStorage.isReserved(key)) return null

        return synchronized(lock) { readValue(pluginId, key) }
    }

    override fun set(
        pluginId: String,
        key: String,
        value: String,
        expires: Long,
    ) {
        if (NovelPluginStorage.isReserved(key)) return
        require(key.length <= NovelPluginStorage.MAX_KEY_CHARS) { "Storage key too long: ${key.length} chars" }
        require(value.length <= NovelPluginStorage.MAX_VALUE_CHARS) {
            "Storage value too large: ${value.length} chars"
        }

        synchronized(lock) {
            val values = load(pluginId)

            if (key !in values && values.size >= NovelPluginStorage.MAX_KEYS) return
            values[key] = Stored(value = value, expires = expires)
            persist(pluginId, values)
        }
    }

    override fun delete(
        pluginId: String,
        key: String,
    ) {
        if (NovelPluginStorage.isReserved(key)) return

        synchronized(lock) {
            val values = load(pluginId)

            if (values.remove(key) != null) persist(pluginId, values)
        }
    }

    override fun keys(pluginId: String): List<String> =
        synchronized(lock) {
            val now = nowMillis()
            val values = load(pluginId)
            val expired = values.filterValues { stored -> stored.expires > 0 && stored.expires <= now }.keys

            if (expired.isNotEmpty()) {
                expired.forEach(values::remove)
                persist(pluginId, values)
            }

            values.keys.filterNot(NovelPluginStorage::isReserved).sorted()
        }

    override fun clear(pluginId: String) {
        synchronized(lock) {
            loaded.remove(pluginId)
            val file = fileFor(pluginId)

            if (file.exists()) check(file.delete()) { "Could not delete ${file.path}" }
        }
    }

    private fun readValue(
        pluginId: String,
        key: String,
    ): String? {
        val values = load(pluginId)
        val stored = values[key] ?: return null

        return if (stored.expires > 0 && stored.expires <= nowMillis()) {
            values.remove(key)
            persist(pluginId, values)
            null
        } else {
            stored.value
        }
    }

    private fun load(pluginId: String): MutableMap<String, Stored> =
        loaded.getOrPut(pluginId) { read(pluginId).toMutableMap() }

    private fun read(pluginId: String): Map<String, Stored> {
        val file = fileFor(pluginId)

        return if (!file.isFile || file.length() > MAX_FILE_BYTES) {
            emptyMap()
        } else {
            try {
                val root = Json.parseToJsonElement(file.readText()) as? JsonObject

                if (root == null) emptyMap() else parse(root)
            } catch (_: IOException) {
                emptyMap()
            } catch (_: SerializationException) {
                emptyMap()
            }
        }
    }

    private fun parse(root: JsonObject): Map<String, Stored> =
        buildMap {
            for ((key, element) in root) {
                val stored = storedOf(element)

                if (stored != null) put(key, stored)
            }
        }

    private fun storedOf(element: JsonElement): Stored? = (element as? JsonObject)?.let(::storedOfObject)

    private fun storedOfObject(value: JsonObject): Stored? {
        val text = (value["value"] as? JsonPrimitive)?.contentOrNull ?: return null

        return Stored(
            value = text,
            expires = (value["expires"] as? JsonPrimitive)?.longOrNull ?: 0L,
        )
    }

    private fun persist(
        pluginId: String,
        values: Map<String, Stored>,
    ) {
        val root =
            buildJsonObject {
                for ((key, stored) in values) {
                    put(
                        key,
                        buildJsonObject {
                            put(key = "value", value = stored.value)
                            put(key = "expires", value = stored.expires)
                        },
                    )
                }
            }

        try {
            if (!dir.mkdirs() && !dir.isDirectory) throw IOException("Could not create ${dir.path}")
            writeAtomically(pluginId = pluginId, text = root.toString())
        } catch (e: IOException) {
            throw IllegalStateException("Could not save novel plugin storage for $pluginId", e)
        }
    }

    private fun writeAtomically(
        pluginId: String,
        text: String,
    ) {
        val file = fileFor(pluginId)
        val tmp = File(dir, file.name + ".tmp")

        try {
            tmp.writeText(text)

            if (!tmp.renameTo(file)) throw IOException("Could not replace ${file.path}")
        } catch (e: IOException) {
            tmp.delete()

            throw e
        }
    }

    private fun fileFor(pluginId: String): File = File(dir, pluginFileName(pluginId) + ".json")

    private data class Stored(
        val value: String,
        val expires: Long,
    )

    private companion object {
        const val MAX_FILE_BYTES = 16L shl 20
    }
}
