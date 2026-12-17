package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

/** The entry behind one lazy item key, and the category section it can move in. */
@Immutable
internal data class LibraryDragTarget(
    val section: Section,
    val key: WorkKey,
) {
    /** A category section whose entries a long press can drag, with the entries as they came. */
    @Immutable
    data class Section(
        val sectionId: String,
        val categoryId: Long,
        val entries: List<LibraryEntryItem>,
    )
}
