package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository

/** What the editor reads and writes: the stored work, its edits, picked files and the services. */
internal data class EntryEditStores(
    val library: LibraryRepository,
    val editing: LibraryEditingRepository,
    val coverReader: CoverFileReader,
    val metadata: EntryMetadata,
)
