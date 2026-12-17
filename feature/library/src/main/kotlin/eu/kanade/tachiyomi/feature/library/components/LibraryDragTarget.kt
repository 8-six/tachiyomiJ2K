package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

/** The entry behind one lazy item key, and the category section it sits in. */
@Immutable
internal data class LibraryDragTarget(
    val section: Section,
    val entry: LibraryEntryItem,
) {
    /** A category section whose entries a long press can drag, with the entries as they came. */
    @Immutable
    data class Section(
        val sectionId: String,
        val categoryId: Long,
        val entries: List<LibraryEntryItem>,
    )
}

/** The lazy key of [key]'s entry in this section. */
internal fun LibraryDragTarget.Section.itemKey(key: WorkKey): String = libraryEntryKey(sectionId = sectionId, key = key)

/** The lazy key of an entry in a section; the same work may sit in several categories. */
internal fun libraryEntryKey(
    sectionId: String,
    key: WorkKey,
): String = "$sectionId|${key.sourceId}|${key.path}"
