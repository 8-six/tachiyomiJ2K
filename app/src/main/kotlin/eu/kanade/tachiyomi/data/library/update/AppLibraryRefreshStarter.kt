package eu.kanade.tachiyomi.data.library.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import eu.kanade.tachiyomi.feature.settings.state.LibraryRefreshStarter
import eu.kanade.tachiyomi.feature.settings.state.LibraryRefreshTarget

/** Settings > Advanced's library refreshes run through the library update job, as J2K's startNow with a target. */
@Inject
@ContributesBinding(AppScope::class)
class AppLibraryRefreshStarter(
    private val starter: LibraryUpdateStarter,
) : LibraryRefreshStarter {
    override fun start(target: LibraryRefreshTarget): Boolean =
        starter.start(LibraryUpdateRequest(target = target.updateTarget()))
}

internal fun LibraryRefreshTarget.updateTarget(): LibraryUpdateTarget =
    when (this) {
        LibraryRefreshTarget.COVERS -> LibraryUpdateTarget.COVERS
        LibraryRefreshTarget.METADATA -> LibraryUpdateTarget.DETAILS
        LibraryRefreshTarget.TRACKING -> LibraryUpdateTarget.TRACKING
    }
