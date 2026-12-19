package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter

/** The library's update port for shell tests that never update. */
internal object UnusedLibraryUpdateStarter : LibraryUpdateStarter {
    override fun start(request: LibraryUpdateRequest): Boolean = false

    override fun stop() = Unit
}
