package eu.kanade.tachiyomi.novel.epub

import java.security.MessageDigest

// 8SIX -->

/**
 * Undoes EPUB font obfuscation (`http://www.idpf.org/2008/embedding` and Adobe's
 * `http://ns.adobe.com/pdf/enc#RC`): the font bytes are XORed with a repeating key derived from the book's unique
 * identifier.
 */
object NovelEpubFonts {
    /**
     * The deobfuscated copy of [bytes]. The IDPF algorithm XORs the first 1040 bytes with the SHA-1 of [uniqueIdentifier]
     * with all whitespace (space, tab, CR, LF) removed; the Adobe algorithm XORs the first 1024 bytes with the 16 bytes
     * of the UUID in [uniqueIdentifier]. An unknown [algorithm] leaves the bytes unchanged.
     */
    fun deobfuscate(
        bytes: ByteArray,
        algorithm: String,
        uniqueIdentifier: String,
    ): ByteArray =
        when (algorithm.trim()) {
            IDPF_ALGORITHM -> xorPrefix(bytes, idpfKey(uniqueIdentifier), IDPF_LENGTH)
            ADOBE_ALGORITHM -> adobeKey(uniqueIdentifier)?.let { key -> xorPrefix(bytes, key, ADOBE_LENGTH) } ?: bytes.copyOf()
            else -> bytes.copyOf()
        }

    private fun idpfKey(uniqueIdentifier: String): ByteArray {
        val cleaned =
            uniqueIdentifier.filterNot { it == ' ' || it == '\t' || it == '\r' || it == '\n' }
        return MessageDigest.getInstance("SHA-1").digest(cleaned.toByteArray(Charsets.UTF_8))
    }

    private fun adobeKey(uniqueIdentifier: String): ByteArray? {
        var text = uniqueIdentifier.trim()
        val prefix = "urn:uuid:"
        if (text.lowercase().startsWith(prefix)) text = text.substring(prefix.length)
        val hex = text.replace("-", "").trim()
        if (hex.length != 32) return null
        val key = ByteArray(16)
        try {
            for (i in 0 until 16) key[i] = hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        } catch (e: NumberFormatException) {
            return null
        }
        return key
    }

    private fun xorPrefix(
        bytes: ByteArray,
        key: ByteArray,
        length: Int,
    ): ByteArray {
        val result = bytes.copyOf()
        val count = minOf(result.size, length)
        for (i in 0 until count) result[i] = (result[i].toInt() xor key[i % key.size].toInt()).toByte()
        return result
    }

    private const val IDPF_ALGORITHM = "http://www.idpf.org/2008/embedding"
    private const val ADOBE_ALGORITHM = "http://ns.adobe.com/pdf/enc#RC"
    private const val IDPF_LENGTH = 1040
    private const val ADOBE_LENGTH = 1024
}
// 8SIX <--
