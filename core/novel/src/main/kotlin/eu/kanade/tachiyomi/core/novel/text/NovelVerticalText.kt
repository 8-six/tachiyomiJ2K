package eu.kanade.tachiyomi.core.novel.text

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
    private const val PROLONGED_SOUND_MARK = 0x30FC
    private const val HALFWIDTH_PROLONGED_SOUND_MARK = 0xFF70

    // Letters vote for vertical layout when at least 3 in 10 of them are upright.
    private const val UPRIGHT_SHARE_NUMERATOR = 3L
    private const val UPRIGHT_SHARE_DENOMINATOR = 10L

    private val cjkSymbolsAndPunctuation = 0x3000..0x303F
    private val halfwidthAndFullwidthForms = 0xFF00..0xFFEF
    private val katakana = 0x30A0..0x30FF

    private val rotatedCjkSymbols = ((0x3008..0x3011) + (0x3014..0x301B) + 0x301C + 0x3030).toSet()

    private val uprightSymbols = setOf(0x00A7, 0x00A9, 0x00AE, 0x00B1, 0x00BC, 0x00BD, 0x00BE, 0x00D7, 0x00F7)

    private val uprightBlocks =
        listOf(
            0xFE10..0xFE19,
            0xFE30..0xFE4F,
            0x3400..0x4DBF,
            0x4E00..0x9FFF,
            0xF900..0xFAFF,
            0x20000..0x2A6DF,
            0x2A700..0x2B73F,
            0x2B740..0x2B81F,
            0x2B820..0x2CEAF,
            0x2CEB0..0x2EBEF,
            0x2F800..0x2FA1F,
            0x30000..0x3134F,
            0x31350..0x323AF,
            0x3040..0x309F,
            0x31F0..0x31FF,
            0x1100..0x11FF,
            0x3130..0x318F,
            0xA960..0xA97F,
            0xAC00..0xD7A3,
            0xD7B0..0xD7FF,
            0x3100..0x312F,
            0x31A0..0x31BF,
            0x3190..0x319F,
            0x3200..0x32FF,
            0x3300..0x33FF,
            0x1F200..0x1F2FF,
            0x31C0..0x31EF,
            0x2FF0..0x2FFF,
            0xA000..0xA4CF,
            0x1F300..0x1FAFF,
            0x2600..0x27BF,
        )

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

    private val verticalForms: Map<Char, Char> =
        mapOf(
            '\u3001' to '\uFE11',
            '\u3002' to '\uFE12',
            '\uFF0C' to '\uFE10',
            '\uFF1A' to '\uFE13',
            '\uFF1B' to '\uFE14',
            '\uFF01' to '\uFE15',
            '\uFF1F' to '\uFE16',
            '\u2026' to '\uFE19',
            '\u2025' to '\uFE30',
            '\u300C' to '\uFE41',
            '\u300D' to '\uFE42',
            '\u300E' to '\uFE43',
            '\u300F' to '\uFE44',
            '\uFF08' to '\uFE35',
            '\uFF09' to '\uFE36',
            '\u3014' to '\uFE39',
            '\u3015' to '\uFE3A',
            '\u3010' to '\uFE3B',
            '\u3011' to '\uFE3C',
            '\u300A' to '\uFE3D',
            '\u300B' to '\uFE3E',
            '\u3008' to '\uFE3F',
            '\u3009' to '\uFE40',
            '\uFF5B' to '\uFE37',
            '\uFF5D' to '\uFE38',
        )

    private val verticalFormSourceCodePoints = verticalForms.keys.mapTo(HashSet()) { it.code }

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
    fun isUpright(codePoint: Int): Boolean =
        when {
            codePoint !in 0..Character.MAX_CODE_POINT -> {
                false
            }

            codePoint in verticalFormSourceCodePoints -> {
                true
            }

            codePoint in cjkSymbolsAndPunctuation -> {
                codePoint !in rotatedCjkSymbols
            }

            codePoint in halfwidthAndFullwidthForms -> {
                codePoint !in rotatedFullwidthCodePoints && codePoint != HALFWIDTH_PROLONGED_SOUND_MARK
            }

            codePoint in katakana -> {
                codePoint != PROLONGED_SOUND_MARK
            }

            else -> {
                codePoint in uprightSymbols || uprightBlocks.any { codePoint in it }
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
    fun verticalForm(char: Char): Char = verticalForms[char] ?: char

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
                runs.add(runStart..<index)
                runStart = -1
            }

            index += if (isPair) 2 else 1
        }

        if (runStart >= 0) {
            runs.add(runStart..<text.length)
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

        return uprightLetterCount.toLong() * UPRIGHT_SHARE_DENOMINATOR >= letterCount.toLong() * UPRIGHT_SHARE_NUMERATOR
    }
}
