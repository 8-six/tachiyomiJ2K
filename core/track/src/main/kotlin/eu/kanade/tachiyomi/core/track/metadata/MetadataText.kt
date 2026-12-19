package eu.kanade.tachiyomi.core.track.metadata

/** Helpers shared by the trackers that provide [TrackWorkMetadata]. */
object MetadataText {
    private val lineBreak = Regex("""<\s*br\s*/?\s*>""", RegexOption.IGNORE_CASE)
    private val paragraphEnd = Regex("""<\s*/\s*p\s*>""", RegexOption.IGNORE_CASE)
    private val tag = Regex("""<[^>]+>""")
    private val bbCode =
        Regex(
            """\[/?(?:b|i|u|s|spoiler|quote|center|size|color|url|img|list|code)(?:=[^\]]*)?]""",
            RegexOption.IGNORE_CASE,
        )
    private val manyBlankLines = Regex("""\n{3,}""")

    private val writerRoles = listOf("story", "writer", "author", "original", "script", "creator")
    private val artistRoles = listOf("art", "illustrat", "pencil", "design", "drawing")

    /** The title in the style the user prefers, falling back to the others in a sensible order. */
    fun pickTitle(
        style: String,
        english: String?,
        romaji: String?,
        native: String?,
    ): String? = pickTitle(order = MetadataOptions.orderFor(style), english = english, romaji = romaji, native = native)

    /** The title in the first style of [order] that has one, else any title at all. */
    fun pickTitle(
        order: List<String>,
        english: String?,
        romaji: String?,
        native: String?,
    ): String? {
        val byStyle =
            mapOf(
                MetadataOptions.TITLE_ENGLISH to english,
                MetadataOptions.TITLE_ROMAJI to romaji,
                MetadataOptions.TITLE_NATIVE to native,
            )

        return (order.mapNotNull { byStyle[it] } + listOf(english, romaji, native))
            .firstOrNull { !it.isNullOrBlank() }
            ?.trim()
    }

    /** A description without the HTML or BBCode some services return it with, or null if nothing is left. */
    fun cleanDescription(raw: String?): String? =
        raw?.run {
            replace(regex = lineBreak, replacement = "\n")
                .replace(regex = paragraphEnd, replacement = "\n\n")
                .replace(regex = tag, replacement = "")
                .replace(regex = bbCode, replacement = "")
                .replace(oldValue = "&quot;", newValue = "\"")
                .replace(oldValue = "&#039;", newValue = "'")
                .replace(oldValue = "&lt;", newValue = "<")
                .replace(oldValue = "&gt;", newValue = ">")
                // Last, so an escaped entity like "&amp;lt;" stays the text "&lt;".
                .replace(oldValue = "&amp;", newValue = "&")
                .replace(regex = manyBlankLines, replacement = "\n\n")
                .trim()
                .takeIf { it.isNotEmpty() }
        }

    /** Names for a field like authors: no blanks, no duplicates, in order. */
    fun names(vararg values: String?): String? = names(values.asList())

    /** The same, for a list of names. */
    fun names(values: List<String?>): String? =
        values
            .asSequence()
            .flatMap { it.orEmpty().split(',') }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString(", ")
            .ifEmpty { null }

    /** Tags without blanks or duplicates, in order. */
    fun tags(values: Iterable<String?>): List<String>? {
        val tags = values.asSequence().nonBlankTrimmed().distinctBy { it.lowercase() }

        return tags.toList().takeIf { it.isNotEmpty() }
    }

    /** Other titles without blanks, the main [title] and duplicates, in order. */
    fun alternativeTitles(
        title: String?,
        values: Iterable<String?>,
    ): List<String>? {
        val titles =
            values
                .asSequence()
                .nonBlankTrimmed()
                .filterNot { it.equals(title?.trim(), ignoreCase = true) }
                .distinctBy { it.lowercase() }

        return titles.toList().takeIf { it.isNotEmpty() }
    }

    /**
     * The statuses services use, as [WorkPublishingStatus] constants. Null for ones that tell nothing, like "not yet
     * released".
     */
    fun status(value: String?): Int? =
        when (value?.run { trim().lowercase().replace(oldChar = ' ', newChar = '_') }) {
            "releasing", "ongoing", "current", "currently_publishing", "publishing" -> WorkPublishingStatus.ONGOING
            "finished", "completed", "complete", "released", "ended" -> WorkPublishingStatus.COMPLETED
            "hiatus", "on_hiatus", "paused" -> WorkPublishingStatus.ON_HIATUS
            "cancelled", "canceled", "discontinued", "abandoned" -> WorkPublishingStatus.CANCELLED
            else -> null
        }

    private fun Sequence<String?>.nonBlankTrimmed(): Sequence<String> =
        filterNotNull().map { it.trim() }.filter { it.isNotEmpty() }

    /** Which of a series' people wrote it and which drew it, from the role a service gives each of them. */
    class Credits {
        private val authors = mutableListOf<String>()
        private val artists = mutableListOf<String>()

        fun add(
            name: String?,
            role: String?,
        ) {
            if (name.isNullOrBlank()) return

            val lowercaseRole = role.orEmpty().lowercase()
            val isWriter = writerRoles.any { it in lowercaseRole }
            val isArtist = artistRoles.any { it in lowercaseRole }

            when {
                isWriter && isArtist -> {
                    authors += name
                    artists += name
                }

                isWriter -> {
                    authors += name
                }

                isArtist -> {
                    artists += name
                }

                // Some services don't say what a person did.
                lowercaseRole.isBlank() -> {
                    authors += name
                }
            }
        }

        fun authors(): String? = names(authors)

        fun artists(): String? = names(artists)
    }
}
