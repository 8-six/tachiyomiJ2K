package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibrarySection

/** Everything the grid needs to draw the sections; one stable object per state change. */
@Immutable
internal data class LibraryGridModel(
    val sections: List<LibrarySection>,
    val display: LibraryDisplaySettings,
    val coverRatios: Map<Long, Float>,
    val isHeaderShown: Boolean,
    /** J2K drags entries only while the library is grouped by category and nothing is filtered. */
    val isReorderable: Boolean = false,
)
