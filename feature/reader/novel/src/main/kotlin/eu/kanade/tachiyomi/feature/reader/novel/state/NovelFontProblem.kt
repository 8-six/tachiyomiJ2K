package eu.kanade.tachiyomi.feature.reader.novel.state

/** Why a chosen file was not imported as a font. */
enum class NovelFontProblem {
    /** Not a .ttf or .otf file. */
    UNSUPPORTED_TYPE,

    /** The file does not start like a TrueType or OpenType font, or the system could not load it. */
    NOT_A_FONT,

    /** Larger than [NovelFontValidation.MAX_BYTES]. */
    TOO_LARGE,

    /** The file could not be read or copied. */
    UNREADABLE,
}
