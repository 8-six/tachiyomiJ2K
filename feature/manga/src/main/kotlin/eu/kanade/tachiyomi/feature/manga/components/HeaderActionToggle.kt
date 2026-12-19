package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.runtime.Immutable

/** A header button that stays lit while [isChecked], as J2K's favorite button does, with J2K's long press. */
@Immutable
internal data class HeaderActionToggle(
    val isChecked: Boolean = false,
    val onLongClick: (() -> Unit)? = null,
)
