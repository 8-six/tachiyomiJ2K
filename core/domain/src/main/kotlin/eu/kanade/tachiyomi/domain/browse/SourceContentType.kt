package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind

/** The All | Manga | Novel row of Browse, stored in `source_content_type`. */
enum class SourceContentType(
    val preferenceValue: Int,
) {
    ALL(-1),
    MANGA(0),
    NOVEL(1),
    ;

    fun matches(kind: MediaKind): Boolean =
        when (this) {
            ALL -> true
            MANGA -> kind == MediaKind.MANGA
            NOVEL -> kind == MediaKind.NOVEL
        }

    companion object {
        /** Unknown values read as [ALL], as in J2K. */
        fun fromPreference(value: Int): SourceContentType = entries.find { it.preferenceValue == value } ?: ALL
    }
}
