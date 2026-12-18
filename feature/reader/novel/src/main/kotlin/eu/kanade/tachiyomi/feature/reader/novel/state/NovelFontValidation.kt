package eu.kanade.tachiyomi.feature.reader.novel.state

/** J2K's checks for an imported font, kept apart from the files so they can be tested on the JVM. */
object NovelFontValidation {
    /** Large CJK fonts stay well under this; anything larger is refused before it fills the app's storage. */
    const val MAX_BYTES = 64L * 1024 * 1024

    /** How many leading bytes [problem] needs. */
    const val HEADER_SIZE = 4

    private const val FALLBACK_NAME = "font"
    private val Extensions = setOf("ttf", "otf")
    private val UnsafeCharacters = Regex("""[^\w.\- ]""")

    // TrueType starts with version 1.0 or Apple's "true", OpenType with CFF outlines with "OTTO".
    private val Headers =
        listOf(
            byteArrayOf(0, 1, 0, 0),
            "true".encodeToByteArray(),
            "OTTO".encodeToByteArray(),
        )

    fun isFontName(fileName: String): Boolean = fileName.substringAfterLast('.', "").lowercase() in Extensions

    /**
     * The file name to keep a font chosen as [displayName] under: J2K's character filter, which also removes path
     * separators, so the copy always stays inside the font folder.
     */
    fun fileName(displayName: String): String {
        val cleaned = displayName.trim().replace(UnsafeCharacters, "_").trimStart('.')
        val extension = cleaned.substringAfterLast('.', "")
        val base = cleaned.substringBeforeLast('.', cleaned).takeIf(String::isNotBlank) ?: FALLBACK_NAME

        return if (extension.isEmpty()) base else "$base.${extension.lowercase()}"
    }

    /** Why the file cannot be used, or null when its name, size and first [HEADER_SIZE] bytes look like a font. */
    fun problem(
        fileName: String,
        header: ByteArray,
        size: Long,
    ): NovelFontProblem? =
        when {
            !isFontName(fileName) -> NovelFontProblem.UNSUPPORTED_TYPE
            size > MAX_BYTES -> NovelFontProblem.TOO_LARGE
            Headers.none { expected -> header.take(HEADER_SIZE) == expected.toList() } -> NovelFontProblem.NOT_A_FONT
            else -> null
        }
}
