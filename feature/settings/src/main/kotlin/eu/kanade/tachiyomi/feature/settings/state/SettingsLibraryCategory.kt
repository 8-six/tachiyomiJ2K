package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** A library category as the Library settings list it; [id] is what J2K stores in its category preferences. */
@Immutable
data class SettingsLibraryCategory(
    val id: Long,
    val name: String,
    val isNovel: Boolean = false,
    val isSubcategory: Boolean = false,
)
