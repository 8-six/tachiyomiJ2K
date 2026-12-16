package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryEntry

@Immutable
data class LibraryContentData(
    val entries: List<LibraryEntry> = emptyList(),
    val mangaCategories: List<LibraryCategory> = emptyList(),
    val novelCategories: List<LibraryCategory> = emptyList(),
    val isSmartMergeEnabled: Boolean = true,
)
