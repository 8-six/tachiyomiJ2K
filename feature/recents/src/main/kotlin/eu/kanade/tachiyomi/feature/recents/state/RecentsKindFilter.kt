package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.PreferenceValues

/** The type J2K stores in `recents_content_type`: everything, manga only or novels only. */
enum class RecentsKindFilter(
    val preferenceValue: Int,
    val kind: MediaKind?,
) {
    ALL(PreferenceValues.RECENTS_TYPE_ALL, null),
    MANGA(PreferenceValues.RECENTS_TYPE_MANGA, MediaKind.MANGA),
    NOVEL(PreferenceValues.RECENTS_TYPE_NOVEL, MediaKind.NOVEL),
    ;

    fun accepts(kind: MediaKind): Boolean = this.kind == null || this.kind == kind

    companion object {
        fun fromPreference(value: Int): RecentsKindFilter = entries.firstOrNull { it.preferenceValue == value } ?: ALL
    }
}
