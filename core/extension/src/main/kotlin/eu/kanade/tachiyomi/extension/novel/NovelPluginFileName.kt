package eu.kanade.tachiyomi.extension.novel

import java.security.MessageDigest

/**
 * File-system name of a plugin in the store and in the storage directory. Plain safe ids keep their name; anything
 * else gets a hash suffix, so two ids never share a file and an id cannot escape its parent directory.
 */
internal fun pluginFileName(id: String): String {
    require(id.isNotBlank()) { "Invalid plugin id" }

    val safe = id.replace(NON_ID_CHAR, "_")

    if (safe == id && safe.length <= MAX_NAME_CHARS) return safe

    val prefix = safe.take(MAX_NAME_CHARS - HASH_CHARS - 1).ifEmpty { "plugin" }
    val hash = sha256(id).take(HASH_CHARS)

    return "$prefix-$hash"
}

private fun sha256(text: String): String =
    MessageDigest
        .getInstance("SHA-256")
        .digest(text.toByteArray(Charsets.UTF_8))
        .joinToString(separator = "") { byte -> "%02x".format(byte) }

private const val MAX_NAME_CHARS = 64
private const val HASH_CHARS = 12
private val NON_ID_CHAR = Regex("[^A-Za-z0-9._-]")
