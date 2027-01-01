package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The details to fill the editor with and the covers to pick from. */
@Immutable
data class EntryLookup(
    /** What the services say together, the first one that has a detail deciding it. */
    val fields: EntryLookupFields = EntryLookupFields(),
    val covers: List<EntryCoverChoice> = emptyList(),
    /** The one of [covers] a sync would take. */
    val bestCoverUrl: String? = null,
    /** What each service says by itself, to compare with. */
    val offers: List<EntryLookupOffer> = emptyList(),
    /** The names of the services that could not be reached. */
    val failures: List<String> = emptyList(),
    /** The cover languages the user prefers, first to last, for J2K's sort by language. */
    val coverLanguages: List<String> = emptyList(),
    /** The search itself failed, before any service was asked. */
    val isFailed: Boolean = false,
)
