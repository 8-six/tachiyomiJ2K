package eu.kanade.tachiyomi.core.novel.text

/**
 * Bionic reading: the first part of each word is drawn bold to guide the eye. Only the drawing changes; the text and
 * the reading positions stay the same. Words in scripts written without spaces (Chinese, Japanese) are left alone.
 */
object NovelBionic {
    private const val SHORT_WORD_LENGTH = 3

    // Below the CJK Symbols and Punctuation block every letter belongs to a script that separates words with spaces.
    private const val FIRST_CJK_CODE = 0x3000
    private val UNSPACED_SCRIPTS =
        setOf(Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA)

    /** Bold ranges of [text] as start and end (exclusive) pairs: [start0, end0, start1, end1, …]. */
    fun boldRanges(text: CharSequence): IntArray {
        val ranges = ArrayList<Int>()
        var index = 0

        while (index < text.length) {
            if (!isWordChar(text[index])) {
                index++
                continue
            }

            val start = index

            while (index < text.length && isWordChar(text[index])) index++
            val bold = boldLength(index - start)

            ranges += start
            ranges += start + bold
        }

        return ranges.toIntArray()
    }

    /** How many letters of a word of [length] letters are bold: about half, at least one. */
    fun boldLength(length: Int): Int = if (length <= SHORT_WORD_LENGTH) 1 else (length + 1) / 2

    private fun isWordChar(char: Char): Boolean =
        char.isLetterOrDigit() &&
            (char.code < FIRST_CJK_CODE || Character.UnicodeScript.of(char.code) !in UNSPACED_SCRIPTS)
}
