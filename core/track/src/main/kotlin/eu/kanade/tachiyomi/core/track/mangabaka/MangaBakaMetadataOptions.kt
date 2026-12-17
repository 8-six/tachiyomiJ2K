package eu.kanade.tachiyomi.core.track.mangabaka

/**
 * What the user chose about the details taken from MangaBaka, J2K's `mangabaka_` metadata preferences. The defaults
 * are J2K's.
 *
 * [titleLanguages] are the title languages to try, first to last: language codes, [TITLE_NATIVE] or
 * [TITLE_ROMANIZED]. [coverMode] is [COVER_DEFAULT] for the series cover, or [COVER_LATEST] or [COVER_FIRST] for one
 * of its extra covers, of [coverType] ([COVER_TYPE_ANY] for all) and in the first of [coverLanguages] that has one
 * ([LANGUAGE_ORIGINAL] for the language the series was published in), else in any language. [tagCategories] are the
 * groups of [TAG_CATEGORIES] whose tags are kept, all of them when it's empty.
 */
data class MangaBakaMetadataOptions(
    val titleLanguages: List<String> = DEFAULT_TITLE_LANGUAGES,
    val coverMode: String = COVER_LATEST,
    val coverLanguages: List<String> = emptyList(),
    val coverType: String = COVER_TYPE_ANY,
    val isCoverSafeOnly: Boolean = true,
    val tagCategories: Set<String> = emptySet(),
    val isHidingSpoilerTags: Boolean = true,
    val isHidingExplicitTags: Boolean = false,
) {
    companion object {
        const val TITLE_NATIVE = MangaBakaItem.TITLE_NATIVE
        const val TITLE_ROMANIZED = MangaBakaItem.TITLE_ROMANIZED

        const val LANGUAGE_ANY = "any"
        const val LANGUAGE_ORIGINAL = "original"

        const val COVER_DEFAULT = "default"
        const val COVER_LATEST = "latest"
        const val COVER_FIRST = "first"
        const val COVER_TYPE_ANY = "any"

        const val TAG_GENRES = "Genres"

        /** English, then the original languages, as https://mangabaka.org/pages/announcements/15-titles-v2. */
        val DEFAULT_TITLE_LANGUAGES: List<String> = MangaBakaItem.TITLE_PRIORITIES

        /** The title languages that can be ordered in the settings. */
        val TITLE_LANGUAGES: List<String> =
            DEFAULT_TITLE_LANGUAGES +
                listOf("es", "pt-br", "fr", "de", "it", "id", "ru", "th", "vi", "pl", "tr", "ar")

        val TITLE_CHOICES: List<String> = listOf(TITLE_NATIVE, TITLE_ROMANIZED) + TITLE_LANGUAGES

        val COVER_LANGUAGES: List<String> =
            listOf("en", "ja", "ko", "zh", "es", "pt", "fr", "de", "it", "id", "ru", "th", "vi", "pl", "tr", "ar")

        val COVER_LANGUAGE_CHOICES: List<String> = listOf(LANGUAGE_ORIGINAL) + COVER_LANGUAGES

        /** The groups of MangaBaka's tag tree (https://api.mangabaka.org/v1/tags), plus the genres list. */
        val TAG_CATEGORIES: List<String> =
            listOf(
                TAG_GENRES,
                "Audience Demographics",
                "Themes",
                "Narrative Tropes",
                "Tone",
                "Settings",
                "World Building",
                "Time Period",
                "Locations",
                "Activities",
                "Occupations",
                "Character Archetype",
                "Character Traits",
                "Character Types",
                "Species & Creatures",
                "Relationship",
                "Objects",
                "Sexual Content",
                "Derivative Work",
                "Work Info",
            )
    }
}
