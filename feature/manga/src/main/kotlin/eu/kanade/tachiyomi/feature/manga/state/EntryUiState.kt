package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind

@Immutable
data class EntryUiState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val title: String = "",
    val kind: MediaKind = MediaKind.MANGA,
    val isFavorite: Boolean = false,
    val chapters: List<EntryChapterRow> = emptyList(),
    val readingTarget: EntryReadingTarget? = null,
    val listSettings: EntryListSettings = EntryListSettings(),
    val scanlators: EntryScanlators = EntryScanlators(),
    val isRefreshing: Boolean = false,
    val categoryPick: EntryCategoryPick? = null,
    val link: EntryLink? = null,
    val message: EntryMessage? = null,
    val edit: WorkEditState? = null,
    /** What [chapters] were built from, kept so a download change rebuilds them. */
    val source: EntrySource? = null,
    val downloads: Map<String, EntryChapterDownload> = emptyMap(),
)

fun EntryUiState.reduce(event: EntryEvent): EntryUiState =
    when (event) {
        is EntryEvent.Loaded -> {
            copy(isLoading = false, isMissing = false, source = event.source).rebuilt()
        }

        is EntryEvent.DownloadsChanged -> {
            copy(downloads = event.downloads).rebuilt()
        }

        EntryEvent.Missing -> {
            EntryUiState(isLoading = false, isMissing = true)
        }

        EntryEvent.Resumed -> {
            this
        }

        EntryEvent.RefreshStarted -> {
            copy(isRefreshing = true)
        }

        is EntryEvent.RefreshFinished -> {
            copy(isRefreshing = false, message = event.message ?: message)
        }

        is EntryEvent.CategoryPickOpened -> {
            copy(categoryPick = event.pick)
        }

        is EntryEvent.LinkReady -> {
            copy(link = event.link)
        }

        is EntryEvent.MessageRaised -> {
            copy(message = event.message)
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
    }

private fun EntryUiState.rebuilt(): EntryUiState {
    val source = source ?: return this
    val list = buildChapterList(source = source, downloads = downloads)

    return copy(
        title = source.title ?: source.entry.work.title,
        kind = source.entry.work.kind,
        isFavorite = source.entry.work.isFavorite,
        chapters = list.rows,
        readingTarget = list.readingTarget,
        listSettings = list.settings,
        scanlators = list.scanlators,
    )
}
