package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.LibraryFilter

/** An entry of a filter's menu, with the [filter] that a tap on it leaves. */
@Immutable
internal data class LibraryFilterOption(
    val label: String,
    val isPicked: Boolean,
    val filter: LibraryFilter,
)
