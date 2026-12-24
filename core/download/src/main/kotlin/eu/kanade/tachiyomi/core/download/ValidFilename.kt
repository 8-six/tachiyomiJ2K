package eu.kanade.tachiyomi.core.download

private const val MAX_FILENAME_LENGTH = 240

// The file systems take 255 bytes; ".cbz_tmp" needs 8 of them.
private const val MAX_FILENAME_BYTES = 247
private const val CONTROL_START = 0x00
private const val CONTROL_END = 0x1F
private const val DELETE_CHAR = 0x7F

/** [original] without what a file name cannot hold, within [maxBytes] of UTF-8 so that a suffix still fits. */
fun validFilename(
    original: String,
    maxBytes: Int = MAX_FILENAME_BYTES,
): String {
    val name = original.trim('.', ' ')

    if (name.isEmpty()) return "(invalid)"

    val sanitized =
        buildString(name.length) {
            for (character in name) {
                append(if (isValidFilenameChar(character)) character else '_')
            }
        }

    return sanitized.take(MAX_FILENAME_LENGTH).takeBytes(maxBytes)
}

// Cuts between characters, never inside one or a surrogate pair.
private fun String.takeBytes(maxBytes: Int): String {
    var end = 0
    var bytes = 0

    while (end < length) {
        val next = end + Character.charCount(codePointAt(end))

        bytes += substring(startIndex = end, endIndex = next).toByteArray().size

        if (bytes > maxBytes) break

        end = next
    }

    return substring(startIndex = 0, endIndex = end)
}

private fun isValidFilenameChar(character: Char): Boolean {
    if (character in CONTROL_START.toChar()..CONTROL_END.toChar()) return false

    return when (character) {
        '"', '*', '/', ':', '<', '>', '?', '\\', '|', DELETE_CHAR.toChar() -> false
        else -> true
    }
}
