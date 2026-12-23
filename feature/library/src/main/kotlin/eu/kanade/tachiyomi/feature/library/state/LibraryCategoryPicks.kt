package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind

/** The rows of J2K's "Move to categories", grouped by kind in library order. */
@Immutable
data class LibraryCategoryPicks(
    val items: List<LibraryCategoryPick> = emptyList(),
    /** The kinds of the picked works; a kind with no category yet still gets its "New category". */
    val kinds: List<MediaKind> = emptyList(),
)
