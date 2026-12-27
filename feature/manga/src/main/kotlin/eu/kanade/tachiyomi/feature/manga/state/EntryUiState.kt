package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

@Immutable
data class EntryUiState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val title: String = "",
    val kind: MediaKind = MediaKind.MANGA,
    val isFavorite: Boolean = false,
    val header: EntryHeader = EntryHeader(),
    /** J2K opens the description folded; a tap unfolds it with every genre. */
    val isDescriptionExpanded: Boolean = false,
    /** The cover's main color, read once the cover loads; the screen takes its colors when the header asks. */
    val coverAccent: Int? = null,
    val chapters: List<EntryChapterRow> = emptyList(),
    /** How many chapters the filters and the hidden scanlators leave out of [chapters]. */
    val filteredOut: Int = 0,
    val readingTarget: EntryReadingTarget? = null,
    val readButtonSide: ReadButtonSide = ReadButtonSide.END,
    val listSettings: EntryListSettings = EntryListSettings(),
    val scanlators: EntryScanlators = EntryScanlators(),
    val isRefreshing: Boolean = false,
    /** A first fetch nobody asked for: the chapters' placeholders say it runs, so no indicator covers the header. */
    val isRefreshQuiet: Boolean = false,
    val categoryPick: EntryCategoryPick? = null,
    val servicePick: EntryServicePick? = null,
    val link: EntryLink? = null,
    val message: EntryMessage? = null,
    val removedDownloads: RemovedDownloads? = null,
    val edit: WorkEditState? = null,
    val coverOffers: EntryCoverOffers = EntryCoverOffers(),
    /** What [chapters] were built from, kept so a download change rebuilds them. */
    val source: EntrySource? = null,
    val downloads: Map<String, ChapterDownload> = emptyMap(),
    val selection: EntrySelection = EntrySelection(),
    /** Set while the file creator is to open for an EPUB export. */
    val epubRequest: EntryEpubRequest? = null,
    val isExportingEpub: Boolean = false,
    /** A tracking refresh, a details sync or the search for services runs; the page shows a progress bar. */
    val isAskingTrackers: Boolean = false,
)

@Suppress("CyclomaticComplexMethod") // One flat branch per event; each family has its own reducer.
fun EntryUiState.reduce(event: EntryEvent): EntryUiState =
    when (event) {
        is EntryEvent.Loaded -> {
            copy(isLoading = false, isMissing = false, source = event.source).listed(event.list)
        }

        is EntryEvent.DownloadsChanged -> {
            if (event.list == null) {
                withDownloads(event.downloads)
            } else {
                copy(downloads = event.downloads).listed(event.list)
            }
        }

        EntryEvent.Missing -> {
            EntryUiState(isLoading = false, isMissing = true)
        }

        EntryEvent.Resumed -> {
            this
        }

        is EntryEvent.RefreshStarted -> {
            copy(isRefreshing = true, isRefreshQuiet = !event.isAsked && !hasStoredChapters)
        }

        is EntryEvent.RefreshFinished -> {
            refreshFinished(event)
        }

        is EntryEvent.CategoryPickOpened -> {
            copy(categoryPick = event.pick)
        }

        is EntryEvent.LinkReady -> {
            copy(link = event.link)
        }

        is EntryEvent.RemovedDownloadsAsked -> {
            copy(removedDownloads = event.removed)
        }

        is EntryEvent.MessageRaised -> {
            copy(message = event.message)
        }

        is EntryEvent.ServicePickChanged -> {
            copy(servicePick = event.pick)
        }

        EntryEvent.CategoryPickClosed -> {
            copy(categoryPick = null)
        }

        EntryEvent.LinkHandled -> {
            copy(link = null)
        }

        EntryEvent.MessageShown -> {
            copy(message = null)
        }

        is EntryHeaderEvent -> {
            reduceHeader(event)
        }

        is EntrySelectionEvent -> {
            reduceSelection(event)
        }
    }

private fun EntryUiState.refreshFinished(event: EntryEvent.RefreshFinished): EntryUiState =
    copy(isRefreshing = false, isRefreshQuiet = false, message = event.message ?: message)

private fun EntryUiState.reduceHeader(event: EntryHeaderEvent): EntryUiState =
    when (event) {
        EntryHeaderEvent.DescriptionToggled -> copy(isDescriptionExpanded = !isDescriptionExpanded)
        is EntryHeaderEvent.CoverAccentRead -> copy(coverAccent = event.accent)
    }

/**
 * The kind J2K's "Read as" menu entry offers: the other kind, for a Local EPUB work only. Local EPUBs can be read as
 * a book or as a comic; a merge keeps one kind, and the data layer refuses it.
 */
val EntryUiState.readAsTarget: MediaKind?
    get() =
        when {
            !header.isLocalEpub -> null
            kind == MediaKind.NOVEL -> MediaKind.MANGA
            else -> MediaKind.NOVEL
        }

/** "Export as EPUB" shows for a novel with a downloaded chapter, while no export runs. */
val EntryUiState.isEpubExportable: Boolean
    get() =
        kind == MediaKind.NOVEL &&
            !isExportingEpub &&
            chapters.any { row -> row.download?.status == ChapterDownloadStatus.DOWNLOADED }

/** The selection bar's "Export as EPUB": for a novel with a downloaded pick, while no export runs. */
val EntryUiState.isSelectionEpubExportable: Boolean
    get() =
        kind == MediaKind.NOVEL &&
            !isExportingEpub &&
            chapters.any { row ->
                row.path in selection.paths && row.download?.status == ChapterDownloadStatus.DOWNLOADED
            }

/** The chapters the list skips over, for the count under the header. */
val EntryUiState.missingChapters: Int
    get() = chapters.sumOf { row -> row.missingBefore }

/** The cover color the screen takes: only with J2K's `theme_manga_details` on and once the cover has one. */
val EntryUiState.themeAccent: Int?
    get() = coverAccent.takeIf { header.isCoverThemed }

// A download's progress arrives many times a second, and building the list again for each one stalls the main thread
// on a long work. The list can only change when what is downloaded does; otherwise the rows that moved are replaced.
private fun EntryUiState.withDownloads(next: Map<String, ChapterDownload>): EntryUiState =
    if (isListOutdatedBy(next)) {
        copy(downloads = next).rebuilt()
    } else {
        copy(downloads = next, chapters = chapters.withDownloads(next))
    }

/** Whether [next] changes which chapters are downloaded, which the list's filter and order follow. */
internal fun EntryUiState.isListOutdatedBy(next: Map<String, ChapterDownload>): Boolean =
    next.downloaded() != downloads.downloaded()

private fun Map<String, ChapterDownload>.downloaded(): Set<String> =
    filterValues { download -> download.status == ChapterDownloadStatus.DOWNLOADED }.keys

private fun List<EntryChapterRow>.withDownloads(next: Map<String, ChapterDownload>): List<EntryChapterRow> =
    if (all { row -> row.download == next[row.path] }) {
        this
    } else {
        map { row -> if (row.download == next[row.path]) row else row.copy(download = next[row.path]) }
    }

private fun EntryUiState.rebuilt(): EntryUiState = listed(list = null)

// A list built elsewhere may carry download states that have moved on since; the rows take the current ones.
private fun EntryUiState.listed(list: EntryChapterList?): EntryUiState {
    val source = source ?: return this
    val built = list ?: buildChapterList(source = source, downloads = downloads)
    val rows = built.rows.withDownloads(downloads)

    return copy(
        title = source.title ?: source.entry.work.title,
        kind = source.entry.work.kind,
        isFavorite = source.entry.work.isFavorite,
        header = source.header,
        chapters = rows,
        filteredOut = built.filteredOut,
        readingTarget = built.readingTarget,
        listSettings = built.settings,
        scanlators = built.scanlators,
        selection = selection.within(rows),
    )
}

private val EntryUiState.hasStoredChapters: Boolean
    get() = source?.run { entry.chapters.isNotEmpty() } ?: false

/** Whether the pull indicator shows: always for a refresh the user asked for or one over chapters already shown. */
val EntryUiState.isRefreshIndicatorShown: Boolean
    get() = isRefreshing && !isRefreshQuiet

/**
 * The page has no chapters to show yet and they are on their way: it shows that it is loading, never that there are
 * none, and nothing else asks the source before they come.
 */
val EntryUiState.isAwaitingChapters: Boolean
    get() {
        val isFetchingFirst = isRefreshing && !hasStoredChapters

        return isLoading || isFetchingFirst
    }
