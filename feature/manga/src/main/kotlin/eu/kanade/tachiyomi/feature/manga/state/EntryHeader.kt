package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.ui.markup.MarkupText
import eu.kanade.tachiyomi.domain.library.PublicationStatus

/** J2K's details header: cover, names, status, source, genres and description, with the user's edits applied. */
@Immutable
data class EntryHeader(
    val cover: EntryCover? = null,
    /** The author, or "author, artist" when they differ, as J2K's author line reads. */
    val author: String? = null,
    val status: PublicationStatus = PublicationStatus.UNKNOWN,
    /** Null when the source is not installed. */
    val sourceName: String? = null,
    val genres: List<String> = emptyList(),
    val description: MarkupText = MarkupText(),
    /** J2K leaves share and web view out for the local source, whose works have no web page. */
    val isLocal: Boolean = false,
    /** The source is not installed, so nothing can be downloaded from it. */
    val isSourceMissing: Boolean = false,
    /** A Local work whose chapter files are all EPUB books: J2K offers to read those as a book or as a comic. */
    val isLocalEpub: Boolean = false,
    /** Whether the library has categories of the work's kind, which J2K's "Edit categories" needs. */
    val hasCategories: Boolean = false,
    /** The `theme_manga_details` setting: color the screen from the cover. */
    val isCoverThemed: Boolean = false,
)
