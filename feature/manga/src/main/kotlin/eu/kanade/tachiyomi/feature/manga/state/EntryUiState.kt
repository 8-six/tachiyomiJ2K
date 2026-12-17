package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.session.orderedChapters

@Immutable
data class EntryUiState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val title: String = "",
    val kind: MediaKind = MediaKind.MANGA,
    val chapters: List<EntryChapterRow> = emptyList(),
    val edit: WorkEditState? = null,
)

// The list shows the newest chapter first, the reverse of the reading order, as the J2K default sort does.
fun EntryUiState.reduce(event: EntryEvent): EntryUiState =
    when (event) {
        is EntryEvent.Loaded -> {
            copy(
                isLoading = false,
                isMissing = false,
                title = event.title ?: event.entry.work.title,
                kind = event.entry.work.kind,
                chapters =
                    orderedChapters(event.entry.chapters).asReversed().map { chapter ->
                        EntryChapterRow(
                            path = chapter.path,
                            title = chapter.title,
                            isRead = chapter.isRead,
                            position = chapter.position.index,
                        )
                    },
            )
        }

        EntryEvent.Missing -> {
            EntryUiState(isLoading = false, isMissing = true)
        }

        EntryEvent.Resumed -> {
            this
        }
    }
