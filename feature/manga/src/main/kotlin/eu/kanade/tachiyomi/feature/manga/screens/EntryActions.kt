package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

/** What the details screen reports: navigation for the app, events for its view model. */
@Immutable
data class EntryActions(
    /** The toolbar's back arrow. */
    val onBack: () -> Unit = {},
    val onChapterClick: (chapterPath: String) -> Unit = {},
    /** Names a chapter row for the shared transition to the reader; null when the shell gives no scope. */
    val chapterTransitionKey: (chapterPath: String) -> String? = { null },
    /** Opens a chapter row, telling which chapters the list shows for the reader's return transition. */
    val onChapterRowClick: ((chapterPath: String, visibleChapterPaths: List<String>) -> Unit)? = null,
    val onMigrate: () -> Unit = {},
    val onEditEvent: (EntryEditEvent) -> Unit = {},
    val onWorkEvent: (EntryWorkEvent) -> Unit = {},
    val onChapterEvent: (EntryChapterEvent) -> Unit = {},
    val onListEvent: (EntryListEvent) -> Unit = {},
    val onSelectionEvent: (EntrySelectionEvent) -> Unit = {},
    val onBulkAction: (EntryBulkAction) -> Unit = {},
    /** J2K's toolbar download, remove downloads and mark all entries, after any confirmation. */
    val onMassAction: (EntryMassAction) -> Unit = {},
    val onSuggestionsEvent: (EntrySuggestionsEvent) -> Unit = {},
    /** Opens every suggestion of the work on a screen of their own. */
    val onSuggestionsOpen: () -> Unit = {},
    /** J2K's genre chips: a tap searches the work's source, a long press every source. */
    val onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit = { _, _ -> },
    /** The tracking button, hidden while null. */
    val tracking: EntryTracking? = null,
    /** The merge menu entry, hidden while null. */
    val merge: EntryMerge? = null,
    /** Opens the work's page in the app's WebView; without it the page opens in the browser. */
    val onOpenWebView: ((url: String) -> Unit)? = null,
    /** J2K's "Search library" for the title or author: the library opens with the text in its search. */
    val onLibrarySearch: ((query: String) -> Unit)? = null,
)
