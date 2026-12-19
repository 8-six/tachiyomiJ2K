package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter

internal class FakeLibraryUpdateStarter : LibraryUpdateStarter {
    val started = mutableListOf<LibraryUpdateRequest>()
    var stops = 0
    var isRunning = false

    override fun start(request: LibraryUpdateRequest): Boolean {
        started += request
        val isStarted = !isRunning

        isRunning = true

        return isStarted
    }

    override fun stop() {
        stops++
        isRunning = false
    }
}
