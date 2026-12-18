package eu.kanade.tachiyomi.feature.library.duplicates

import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.domain.library.LibraryDuplicates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** J2K's Find duplicates (Settings > Library): library works added more than once, grouped by title. */
@Inject
class DuplicatesViewModel(
    private val library: LibraryRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(DuplicatesUiState())

    val state: StateFlow<DuplicatesUiState> = mutableState.asStateFlow()

    /** Reads the library again; the page runs it each time it shows, as J2K does after a migration. */
    suspend fun refresh() {
        val groups = LibraryDuplicates.group(library.getLibraryEntries())

        mutableState.update {
            DuplicatesUiState(
                isLoading = false,
                groups = groups.map { group -> DuplicateGroup(group.map { entry -> entry.toDuplicateEntry() }) },
            )
        }
    }
}
