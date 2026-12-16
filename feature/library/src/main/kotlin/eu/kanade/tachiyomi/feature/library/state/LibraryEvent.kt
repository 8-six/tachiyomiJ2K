package eu.kanade.tachiyomi.feature.library.state

sealed interface LibraryEvent {
    data class ImportPicked(
        val uri: String,
    ) : LibraryEvent

    data object ImportStatusDismissed : LibraryEvent

    data class EntriesLoaded(
        val rows: List<LibraryRow>,
    ) : LibraryEvent

    data class ImportFinished(
        val status: LibraryImportStatus,
    ) : LibraryEvent

    data object Resumed : LibraryEvent
}
