package eu.kanade.tachiyomi.util.chapter

import eu.kanade.tachiyomi.data.database.models.Chapter

// 8SIX -->

/**
 * Chapter names as "Chapter 3: Perfect Mismatch" instead of whatever the source sends ("Ch. 3 - Perfect Mismatch",
 * "Vol.1 Chapter 3", "Episode 3"). See [eu.kanade.tachiyomi.data.preference.PreferencesHelper.chapterNameFormat].
 */
object ChapterTitles {
    /** The source's own name. */
    const val FORMAT_SOURCE = 0

    /** "Chapter 3: Title", or "Chapter 3" when the chapter has no title. */
    const val FORMAT_NUMBER_AND_TITLE = 1

    /** As [FORMAT_NUMBER_AND_TITLE] when every chapter of the series has a title, otherwise only "Chapter 3". */
    const val FORMAT_CONSISTENT = 2

    // "Vol. 2", "Volume 2 -", "S2" style prefixes
    private val volumePrefix = Regex("""^(?:vol(?:ume)?|season|s)\.?\s*\d+(?:[.,]\d+)?\s*[-–—:|,.]?\s*""", RegexOption.IGNORE_CASE)

    // "Chapter 3", "Ch. 3.5", "Episode 3", "Capítulo 3", "#3", then an optional separator
    private val numberWithWord =
        Regex(
            """^(?:chapter|chap|ch|episode|ep|cap[ií]tulo|cap|chương|bölüm|kapitel)\.?\s*#?\d+(?:[.,]\d+)?[a-z]?\s*(?:[-–—:|.]\s*)?""",
            RegexOption.IGNORE_CASE,
        )

    // A bare number only counts as the chapter number when a separator or nothing follows it ("3 - Title", "3"),
    // so a title like "100 Days Later" stays whole
    private val bareNumber = Regex("""^#?\d+(?:[.,]\d+)?\s*(?:[-–—:|.]\s*|$)""")

    /** The title part of a chapter name, without its volume and number, or null if it has none. */
    fun titleOf(name: String): String? {
        var rest = name.trim()
        rest = rest.replace(volumePrefix, "")
        val stripped = numberWithWord.find(rest) ?: bareNumber.find(rest)
        if (stripped != null) rest = rest.substring(stripped.range.last + 1)
        rest = rest.trim().trim('-', '–', '—', ':', '|').trim()
        return rest.takeIf { it.isNotEmpty() }
    }

    /** Whether every chapter in [chapters] has a title of its own. */
    fun allHaveTitles(chapters: Collection<Chapter>): Boolean = chapters.isNotEmpty() && chapters.all { titleOf(it.name) != null }

    // Whether all chapters of a series have titles, per manga id, kept as the chapters are loaded
    private val titledSeries = HashMap<Long, Boolean>()

    fun remember(
        mangaId: Long?,
        chapters: Collection<Chapter>,
    ) {
        mangaId ?: return
        val titled = allHaveTitles(chapters)
        synchronized(titledSeries) { titledSeries[mangaId] = titled }
    }

    /** Whether all chapters of the series have titles, or null when its chapters were not loaded yet. */
    fun isSeriesTitled(mangaId: Long?): Boolean? = mangaId?.let { synchronized(titledSeries) { titledSeries[it] } }

    /**
     * The name to show for a chapter in [format].
     *
     * @param numberName "Chapter 3" for the chapter, or null when its number isn't known (then the source's name is
     * kept, there is nothing to rebuild it from).
     * @param chapterWithTitle formats the number name and the title, like "Chapter 3: Title".
     */
    fun format(
        format: Int,
        name: String,
        numberName: String?,
        seriesTitled: Boolean?,
        chapterWithTitle: (String, String) -> String,
    ): String {
        if (format == FORMAT_SOURCE || numberName == null) return name
        val showTitle = format == FORMAT_NUMBER_AND_TITLE || seriesTitled != false
        val title = if (showTitle) titleOf(name) else null
        return if (title != null) chapterWithTitle(numberName, title) else numberName
    }
}
// 8SIX <--
