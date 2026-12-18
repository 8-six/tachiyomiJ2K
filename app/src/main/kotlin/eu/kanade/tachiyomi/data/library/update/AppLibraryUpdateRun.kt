package eu.kanade.tachiyomi.data.library.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.feature.library.state.LibraryUpdateRun
import kotlinx.coroutines.flow.StateFlow

/** The library screen follows the running update job through its run state. */
@Inject
@ContributesBinding(AppScope::class)
class AppLibraryUpdateRun(
    private val runState: LibraryUpdateRunState,
) : LibraryUpdateRun {
    override val request: StateFlow<LibraryUpdateRequest?>
        get() = runState.current
}
