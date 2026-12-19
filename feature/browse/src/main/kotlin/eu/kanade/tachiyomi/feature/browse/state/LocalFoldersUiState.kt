package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable

@Immutable
data class LocalFoldersUiState(
    val isLoading: Boolean = true,
    val folders: List<LocalFolderRow> = emptyList(),
    val notice: LocalFoldersNotice? = null,
)

/** The events that only change what this screen holds; the others go through the grants and the preference. */
fun LocalFoldersUiState.reduce(event: LocalFoldersEvent): LocalFoldersUiState =
    when (event) {
        LocalFoldersEvent.NoticeShown -> {
            copy(notice = null)
        }

        is LocalFoldersEvent.FolderPicked,
        is LocalFoldersEvent.FolderRemoved,
        LocalFoldersEvent.Resumed,
        -> {
            this
        }
    }
