package eu.kanade.tachiyomi.novel.text

// 8SIX -->

/**
 * Vertical-text helpers for `writing-mode: vertical-rl`.
 *
 * Vertical text there is drawn by rotating a horizontal layout 90 degrees clockwise, so
 * glyphs that must stay upright are counter-rotated and everything else stays sideways,
 * like Latin letters. [isUpright] is a simplified UAX #50 test: the "U", "Tu" and "Tr"
 * characters of the listed East Asian blocks count as upright, the "R" characters do not.
 *
 * Two deliberate overrides apply on top of the block ranges:
 *
 * - A character that [verticalForm] maps to an upright vertical presentation form is
 *   upright itself, because the caller draws the mapped form. This covers base-"R"
 *   characters such as U+FF08, U+FF1A, U+3008 and U+2026, whose forms U+FE35, U+FE13,
 *   U+FE3F and U+FE19 are upright.
 * - The prolonged sound marks U+30FC and U+FF70, the wave dash U+301C, the fullwidth
 *   tilde U+FF5E, the em dash U+2014 and the horizontal bar U+2015 rotate, so they are
 *   not upright and [verticalForm] leaves them unchanged. The named fullwidth and
 *   halfwidth brackets and symbols in [rotatedFullwidthCodePoints] likewise rotate,
 *   while the remaining U+FF00 to U+FFEF forms, including halfwidth katakana other than
 *   U+FF70, are upright.
 */
object NovelVerticalText {
    private val rotatedFullwidthCodePoints =
        setOf(
            0xFF08,
            0xFF09,
            0xFF0D,
            0xFF1A,
            0xFF1B,
            0xFF1C,
            0xFF1D,
            0xFF1E,
            0xFF3B,
            0xFF3D,
            0xFF3F,
            0xFF5B,
            0xFF5C,
            0xFF5D,
            0xFF5E,
            0xFF5F,
            0xFF60,
            0xFF62,
            0xFF63,
        )

    private val verticalFormSourceCodePoints =
        setOf(
            0x2025,
            0x2026,
            0x3001,
            0x3002,
            0x3008,
            0x3009,
            0x300A,
            0x300B,
            0x300C,
            0x300D,
            0x300E,
            0x300F,
            0x3010,
            0x3011,
            0x3014,
            0x3015,
            0xFF01,
            0xFF08,
            0xFF09,
            0xFF0C,
            0xFF1A,
            0xFF1B,
            0xFF1F,
            0xFF5B,
            0xFF5D,
        )

    /**
     * Returns whether [codePoint] is drawn upright in vertical text.
     *
     * Upright are the CJK Unified Ideographs (extensions A to H and the compatibility
     * blocks), Hiragana, Katakana, Katakana Phonetic Extensions, Hangul syllables and
     * Jamo, Bopomofo, CJK Symbols and Punctuation except the rotating brackets, dashes
     * and wave dash, Enclosed CJK, CJK Compatibility, Kanbun, CJK strokes, Ideographic
     * Description characters, Yi, emoji, the vertical presentation forms U+FE10 to
     * U+FE19 and U+FE30 to U+FE4F, every [verticalForm] source, and the symbols U+00A7,
     * U+00A9, U+00AE, U+00B1, U+00BC to U+00BE, U+00D7 and U+00F7. Everything else,
     * including Latin, digits, Cyrillic and ASCII punctuation, rotates.
     */
    fun isUpright(codePoint: Int): Boolean {
        if (codePoint < 0 || codePoint > 0x10FFFF) {
            return false
        }
        if (codePoint in verticalFormSourceCodePoints) {
            return true
        }
        return when (codePoint) {
            in 0xFE10..0xFE19,
            in 0xFE30..0xFE4F,
            -> true
            in 0x3000..0x303F -> !isRotatedCjkSymbol(codePoint)
            in 0xFF00..0xFFEF -> codePoint !in rotatedFullwidthCodePoints && codePoint != 0xFF70
            in 0x3400..0x4DBF,
            in 0x4E00..0x9FFF,
            in 0xF900..0xFAFF,
            in 0x20000..0x2A6DF,
            in 0x2A700..0x2B73F,
            in 0x2B740..0x2B81F,
            in 0x2B820..0x2CEAF,
            in 0x2CEB0..0x2EBEF,
            in 0x2F800..0x2FA1F,
            in 0x30000..0x3134F,
            in 0x31350..0x323AF,
            -> true
            in 0x3040..0x309F -> true
            in 0x30A0..0x30FF -> codePoint != 0x30FC
            in 0x31F0..0x31FF -> true
            in 0x1100..0x11FF,
            in 0x3130..0x318F,
            in 0xA960..0xA97F,
            in 0xAC00..0xD7A3,
            in 0xD7B0..0xD7FF,
            -> true
            in 0x3100..0x312F,
            in 0x31A0..0x31BF,
            -> true
            in 0x3190..0x319F,
            in 0x3200..0x32FF,
            in 0x3300..0x33FF,
            in 0x1F200..0x1F2FF,
            -> true
            in 0x31C0..0x31EF,
            in 0x2FF0..0x2FFF,
            -> true
            in 0xA000..0xA4CF -> true
            in 0x1F300..0x1FAFF,
            in 0x2600..0x27BF,
            -> true
            0x00A7,
            0x00A9,
            0x00AE,
            0x00B1,
            in 0x00BC..0x00BE,
            0x00D7,
            0x00F7,
            -> true
            else -> false
        }
    }

    /**
     * Returns the vertical presentation form of [char], or [char] itself when it has none.
     *
     * Mapped are ideographic comma and full stop, fullwidth comma, colon, semicolon,
     * exclamation and question marks, horizontal and two-dot ellipses, and the corner,
     * white corner, parenthesis, black lenticular, tortoise shell, double angle, angle
     * and curly brackets. The prolonged sound mark U+30FC, wave dash U+301C, fullwidth
     * tilde U+FF5E, em dash U+2014 and horizontal bar U+2015 are deliberately unmapped:
     * they rotate in vertical text, so they keep their horizontal form and [isUpright]
     * returns false for them.
     */
    fun verticalForm(char: Char): Char =
        when (char) {
            '\u3001' -> '\uFE11'
            '\u3002' -> '\uFE12'
            '\uFF0C' -> '\uFE10'
            '\uFF1A' -> '\uFE13'
            '\uFF1B' -> '\uFE14'
            '\uFF01' -> '\uFE15'
            '\uFF1F' -> '\uFE16'
            '\u2026' -> '\uFE19'
            '\u2025' -> '\uFE30'
            '\u300C' -> '\uFE41'
            '\u300D' -> '\uFE42'
            '\u300E' -> '\uFE43'
            '\u300F' -> '\uFE44'
            '\uFF08' -> '\uFE35'
            '\uFF09' -> '\uFE36'
            '\u3014' -> '\uFE39'
            '\u3015' -> '\uFE3A'
            '\u3010' -> '\uFE3B'
            '\u3011' -> '\uFE3C'
            '\u300A' -> '\uFE3D'
            '\u300B' -> '\uFE3E'
            '\u3008' -> '\uFE3F'
            '\u3009' -> '\uFE40'
            '\uFF5B' -> '\uFE37'
            '\uFF5D' -> '\uFE38'
            else -> char
        }

    /**
     * Returns the maximal ranges of consecutive upright code points in [text].
     *
     * Range bounds are char indices, so a surrogate pair counts as two chars and an
     * upright supplementary character forms a range covering both of its chars.
     */
    fun uprightRuns(text: CharSequence): List<IntRange> {
        val runs = mutableListOf<IntRange>()
        var runStart = -1
        var index = 0
        while (index < text.length) {
            val first = text[index]
            val isPair =
                Character.isHighSurrogate(first) &&
                    index + 1 < text.length &&
                    Character.isLowSurrogate(text[index + 1])
            val codePoint =
                if (isPair) {
                    Character.toCodePoint(first, text[index + 1])
                } else {
                    first.code
                }
            if (isUpright(codePoint)) {
                if (runStart < 0) {
                    runStart = index
                }
            } else if (runStart >= 0) {
                runs.add(runStart..index - 1)
                runStart = -1
            }
            index += if (isPair) 2 else 1
        }
        if (runStart >= 0) {
            runs.add(runStart..text.length - 1)
        }
        return runs
    }

    /**
     * Returns whether at least 30 percent of the letters in [text] are upright.
     *
     * Only code points for which `Character.isLetter` holds count, in both the total and
     * among the upright ones, so digits and punctuation do not vote. Text without any
     * letter returns false.
     */
    fun isMostlyCjk(text: CharSequence): Boolean {
        var letterCount = 0
        var uprightLetterCount = 0
        var index = 0
        while (index < text.length) {
            val first = text[index]
            val isPair =
                Character.isHighSurrogate(first) &&
                    index + 1 < text.length &&
                    Character.isLowSurrogate(text[index + 1])
            val codePoint =
                if (isPair) {
                    Character.toCodePoint(first, text[index + 1])
                } else {
                    first.code
                }
            if (Character.isLetter(codePoint)) {
                letterCount++
                if (isUpright(codePoint)) {
                    uprightLetterCount++
                }
            }
            index += if (isPair) 2 else 1
        }
        if (letterCount == 0) {
            return false
        }
        return uprightLetterCount.toLong() * 10L >= letterCount.toLong() * 3L
    }

    private fun isRotatedCjkSymbol(codePoint: Int): Boolean =
        codePoint in 0x3008..0x3011 ||
            codePoint in 0x3014..0x301B ||
            codePoint == 0x301C ||
            codePoint == 0x3030
}
// 8SIX <--
