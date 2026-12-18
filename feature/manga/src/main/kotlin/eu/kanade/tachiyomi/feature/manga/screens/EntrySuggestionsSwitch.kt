package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Immutable

/** The sort sheet's J2K switch that shows or hides the details screen's suggestions row. */
@Immutable
data class EntrySuggestionsSwitch(
    val isChecked: Boolean,
    val onChange: (Boolean) -> Unit,
)
