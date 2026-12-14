package eu.kanade.tachiyomi.novel.plugins

import com.dokar.quickjs.QuickJs
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Compiles the runtime and each plugin once and keeps the QuickJS bytecode, in memory and in [dir] when given, so a
 * cold start evaluates bytecode instead of parsing about 600 KB of JavaScript. Keys hold the source hash and the
 * engine version: an app or plugin update, or a new QuickJS, compiles again.
 */
class NovelBytecodeCache(
    private val dir: File?,
    private val runtimeSource: () -> String,
) {
    private val cacheLock = Any()
    private val runtimeSourceText by lazy(runtimeSource)
    private val runtimeKeys = ConcurrentHashMap<String, String>()

    @Volatile
    private var runtimeBytecode: Pair<String, ByteArray>? = null

    fun runtime(js: QuickJs): ByteArray {
        val source = runtimeSourceText
        // Hashing the 600 KB runtime source on every call would cost more than reading the cached bytecode.
        val key =
            runtimeKeys.getOrPut(js.version) {
                RUNTIME_PREFIX + sha256(js.version + "\n" + source).take(KEY_LENGTH)
            }

        val cached = runtimeBytecode?.takeIf { it.first == key }

        if (cached != null) return cached.second

        return synchronized(cacheLock) {
            runtimeBytecode?.takeIf { it.first == key }?.second
                ?: (
                    load(key)
                        ?: js.compile(code = source, filename = "runtime.js").also { store(RUNTIME_PREFIX, key, it) }
                ).also { runtimeBytecode = key to it }
        }
    }

    fun plugin(
        js: QuickJs,
        pluginId: String,
        code: String,
    ): ByteArray {
        val prefix = PLUGIN_PREFIX + safeName(pluginId) + "-"
        val key = prefix + sha256(js.version + "\n" + code).take(KEY_LENGTH)

        synchronized(cacheLock) { load(key) }?.let { return it }
        val compiled = js.compile(code = NovelJsContext.wrapPlugin(code), filename = "plugin:$pluginId")

        return synchronized(cacheLock) {
            load(key) ?: compiled.also { store(prefix, key, it) }
        }
    }

    /** Drops the plugin's bytecode: it was uninstalled. */
    fun remove(pluginId: String) {
        val prefix = PLUGIN_PREFIX + safeName(pluginId) + "-"

        synchronized(cacheLock) {
            dir?.listFiles { file -> isCacheFileOf(prefix, file.name) }?.forEach(File::delete)
        }
    }

    private fun load(key: String): ByteArray? {
        val directory = dir ?: return null
        val file =
            File(directory, cacheFileName(key))
                .takeIf { it.isFile && it.length() <= MAX_CACHE_FILE_BYTES }

        return try {
            file?.readBytes()
        } catch (_: IOException) {
            null
        }
    }

    private fun store(
        prefix: String,
        key: String,
        bytes: ByteArray,
    ) {
        val directory = dir ?: return

        try {
            directory.mkdirs()
            directory
                .listFiles { file -> isCacheFileOf(prefix, file.name) && file.name != cacheFileName(key) }
                ?.forEach(File::delete)
            val target = File(directory, cacheFileName(key))
            val tmp = File(directory, cacheFileName(key) + CACHE_TEMP_SUFFIX)

            tmp.writeBytes(bytes)

            if (!tmp.renameTo(target)) tmp.delete()
        } catch (_: IOException) {
            // The cache is optional; the compiled bytecode is still used.
        }
    }

    private companion object {
        const val KEY_LENGTH = 16
        const val MAX_CACHE_FILE_BYTES = 8 shl 20
        const val MAX_NAME_CHARS = 64
        const val NAME_HASH_CHARS = 12
        const val HEX_MASK = 0x0f
        const val BYTE_MASK = 0xff
        const val RUNTIME_PREFIX = "runtime-"
        const val PLUGIN_PREFIX = "plugin-"
        const val CACHE_SUFFIX = ".qjsc"
        const val CACHE_TEMP_SUFFIX = ".tmp"
        const val HEX_HIGH_SHIFT = 4
        const val HEX_DIGITS = "0123456789abcdef"
        val NON_ID_CHAR = Regex("[^A-Za-z0-9._-]")

        fun cacheFileName(key: String): String = key + CACHE_SUFFIX

        // A prefix alone also matches the files of a plugin whose id starts with this id plus a dash.
        fun isCacheFileOf(
            prefix: String,
            name: String,
        ): Boolean {
            if (!name.startsWith(prefix)) return false
            val rest = name.substring(prefix.length).removeSuffix(CACHE_TEMP_SUFFIX)

            return rest.length == KEY_LENGTH + CACHE_SUFFIX.length &&
                rest.endsWith(CACHE_SUFFIX) &&
                rest.take(KEY_LENGTH).all { it in HEX_DIGITS }
        }

        fun safeName(id: String): String {
            val cleaned = id.replace(NON_ID_CHAR, "_").take(MAX_NAME_CHARS)

            return if (cleaned == id && cleaned.isNotEmpty()) {
                cleaned
            } else {
                "$cleaned-${sha256(id).take(NAME_HASH_CHARS)}"
            }
        }

        fun sha256(text: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))

            return buildString(digest.size * 2) {
                for (byte in digest) {
                    val value = byte.toInt() and BYTE_MASK

                    append(HEX_DIGITS[value ushr HEX_HIGH_SHIFT])
                    append(HEX_DIGITS[value and HEX_MASK])
                }
            }
        }
    }
}
