package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The details to fill the editor with and the covers to pick from. */
@Immutable
data class EntryLookup(
    val fields: EntryLookupFields = EntryLookupFields(),
    val covers: List<EntryCoverChoice> = emptyList(),
    val failures: List<String> = emptyList(),
)
