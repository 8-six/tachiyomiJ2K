package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** What one [service] says of the work. */
@Immutable
data class EntryLookupOffer(
    val service: String,
    val fields: EntryLookupFields,
)
