package eu.kanade.tachiyomi.source.local

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

private val UTF16_BE_BOM = byteArrayOf(0xFE.toByte(), 0xFF.toByte())
private val UTF16_LE_BOM = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
private val XML_ENCODING = Regex("""<\?xml[^>]*encoding\s*=\s*["']([A-Za-z0-9._-]+)["']""")
private val META_CHARSET = Regex("""<meta[^>]*charset\s*=\s*["']?([A-Za-z0-9._-]+)""", RegexOption.IGNORE_CASE)

private const val CHARSET_SCAN_BYTES = 1024
private const val HEX_RADIX = 16
private const val ESCAPE_LENGTH = 3
private const val LETTER_DIGIT_OFFSET = 10

/** The charset from the BOM, the XML declaration or a meta tag. UTF-8 when none is declared or the name is unknown. */
internal fun charsetOf(bytes: ByteArray): Charset {
    val head = bytes.copyOfRange(fromIndex = 0, toIndex = bytes.size.coerceAtMost(CHARSET_SCAN_BYTES))
    val text = head.toString(Charsets.ISO_8859_1)
    val declared = XML_ENCODING.firstGroup(text) ?: META_CHARSET.firstGroup(text)

    return when {
        bytes.startsWith(UTF16_BE_BOM) -> Charsets.UTF_16BE
        bytes.startsWith(UTF16_LE_BOM) -> Charsets.UTF_16LE
        else -> declared?.let { orNullOnBadCharset(it) } ?: Charsets.UTF_8
    }
}

/**
 * [href] relative to the file at [base] as an archive path. Parent segments stop at the archive root, so a link such
 * as ../../x cannot name a path outside the archive.
 */
internal fun resolveArchivePath(
    base: String,
    href: String,
): String {
    val target = href.substringBefore('#')

    if (target.isEmpty()) {
        return base
    }

    val parts = if (target.startsWith("/")) mutableListOf() else base.split('/').dropLast(1).toMutableList()

    for (part in target.trimStart('/').split('/')) {
        when (part) {
            "", "." -> Unit
            ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
            else -> parts += part
        }
    }

    return percentDecode(parts.joinToString("/"))
}

/** Decodes %XX sequences as UTF-8. "+" stays, unlike form decoding. */
internal fun percentDecode(text: String): String {
    if ('%' !in text) {
        return text
    }

    val out = ByteArrayOutputStream()
    var i = 0

    while (i < text.length) {
        val value = if (text[i] == '%' && i + ESCAPE_LENGTH <= text.length) text.hexByteAt(i + 1) else null

        if (value != null) {
            out.write(value)
            i += ESCAPE_LENGTH
        } else {
            out.write(text[i].toString().toByteArray(Charsets.UTF_8))
            i++
        }
    }

    return String(out.toByteArray(), Charsets.UTF_8)
}

private fun Regex.firstGroup(text: String): String? = find(text)?.run { groupValues[1] }

private fun String.hexByteAt(index: Int): Int? {
    val high = hexValue(this[index])
    val low = hexValue(this[index + 1])

    return if (high >= 0 && low >= 0) high * HEX_RADIX + low else null
}

// Only ASCII hex digits: toIntOrNull(16) also accepts a sign and non-ASCII digits.
private fun hexValue(char: Char): Int =
    when (char) {
        in '0'..'9' -> char - '0'
        in 'a'..'f' -> char - 'a' + LETTER_DIGIT_OFFSET
        in 'A'..'F' -> char - 'A' + LETTER_DIGIT_OFFSET
        else -> -1
    }

private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

private fun orNullOnBadCharset(name: String): Charset? =
    try {
        Charset.forName(name)
    } catch (_: IllegalArgumentException) {
        null
    }
