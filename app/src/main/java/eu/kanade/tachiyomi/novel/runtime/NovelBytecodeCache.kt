package eu.kanade.tachiyomi.novel.runtime

import com.dokar.quickjs.QuickJs
import java.io.File
import java.security.MessageDigest

// 8SIX -->

/**
 * Compiles the runtime and each plugin once and keeps the QuickJS bytecode, in memory and in [dir] when given, so a
 * cold start evaluates bytecode instead of parsing about 600 KB of JavaScript. Keys hold the source hash and the
 * engine version: an app or plugin update, or a new QuickJS, compiles again.
 */
class NovelBytecodeCache(
    private val dir: File?,
    private val runtimeSource: () -> String,
) {
    private val runtimeSourceText by lazy(runtimeSource)

    @Volatile
    private var runtimeBytecode: Pair<String, ByteArray>? = null

    fun runtime(js: QuickJs): ByteArray {
        val key = "runtime-" + sha256(js.version + "\n" + runtimeSourceText).take(KEY_LENGTH)
        runtimeBytecode?.takeIf { it.first == key }?.let { return it.second }
        synchronized(this) {
            runtimeBytecode?.takeIf { it.first == key }?.let { return it.second }
            val bytes = load(key) ?: js.compile(runtimeSourceText, "runtime.js", false).also { store("runtime-", key, it) }
            runtimeBytecode = key to bytes
            return bytes
        }
    }

    fun plugin(
        js: QuickJs,
        pluginId: String,
        code: String,
    ): ByteArray {
        val prefix = "plugin-" + safeName(pluginId) + "-"
        val key = prefix + sha256(js.version + "\n" + code).take(KEY_LENGTH)
        return load(key)
            ?: js.compile(NovelJsContext.wrapPlugin(code), "plugin:$pluginId", false).also { store(prefix, key, it) }
    }

    /** Drops the plugin's bytecode: it was uninstalled. */
    fun remove(pluginId: String) {
        val prefix = "plugin-" + safeName(pluginId) + "-"
        dir?.listFiles { f -> f.name.startsWith(prefix) }?.forEach(File::delete)
    }

    private fun load(key: String): ByteArray? = dir?.let { File(it, "$key.qjsc") }?.takeIf(File::isFile)?.readBytes()

    private fun store(
        prefix: String,
        key: String,
        bytes: ByteArray,
    ) {
        val dir = dir ?: return
        runCatching {
            dir.mkdirs()
            // Older versions of the same file are of no use any more
            dir.listFiles { f -> f.name.startsWith(prefix) && f.name != "$key.qjsc" }?.forEach(File::delete)
            val tmp = File(dir, "$key.qjsc.tmp")
            tmp.writeBytes(bytes)
            tmp.renameTo(File(dir, "$key.qjsc"))
        }
    }

    private companion object {
        const val KEY_LENGTH = 16

        fun safeName(id: String) = id.replace(Regex("[^A-Za-z0-9._]"), "_")

        fun sha256(text: String): String =
            MessageDigest
                .getInstance("SHA-256")
                .digest(text.toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}
// 8SIX <--
