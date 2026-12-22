package eu.kanade.tachiyomi.novel.text

// 8SIX -->

/**
 * Bionic reading: the first part of each word is drawn bold to guide the eye. Only the drawing changes; the text and
 * the reading positions stay the same. Words in scripts written without spaces (Chinese, Japanese) are left alone.
 */
object NovelBionic {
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
    fun boldLength(length: Int): Int =
        when {
            length <= 3 -> 1
            else -> (length + 1) / 2
        }

    private fun isWordChar(char: Char): Boolean {
        if (!char.isLetterOrDigit()) return false
        if (char.code < 0x3000) return true
        return when (Character.UnicodeScript.of(char.code)) {
            Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA -> false
            else -> true
        }
    }
}
// 8SIX <--
