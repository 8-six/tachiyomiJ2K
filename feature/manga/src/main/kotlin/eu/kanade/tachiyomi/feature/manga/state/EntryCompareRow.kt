package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** One detail where a service differs from the editor; [offers] are only the services that differ. */
@Immutable
data class EntryCompareRow(
    val field: EntryCompareField,
    val offers: List<EntryLookupOffer>,
)
