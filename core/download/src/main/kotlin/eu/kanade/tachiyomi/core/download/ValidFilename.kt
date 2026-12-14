package eu.kanade.tachiyomi.core.download

private const val MAX_FILENAME_LENGTH = 240
private const val CONTROL_START = 0x00
private const val CONTROL_END = 0x1F
private const val DELETE_CHAR = 0x7F

fun validFilename(original: String): String {
    val name = original.trim('.', ' ')

    if (name.isEmpty()) return "(invalid)"

    val sanitized =
        buildString(name.length) {
            for (character in name) {
                append(if (isValidFilenameChar(character)) character else '_')
            }
        }

    return sanitized.take(MAX_FILENAME_LENGTH)
}

private fun isValidFilenameChar(character: Char): Boolean {
    if (character in CONTROL_START.toChar()..CONTROL_END.toChar()) return false

    return when (character) {
        '"', '*', '/', ':', '<', '>', '?', '\\', '|', DELETE_CHAR.toChar() -> false
        else -> true
    }
}
