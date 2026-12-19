package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter

/** Records the updates the library asked for; [isQueuing] is what each start returns. */
internal class FakeLibraryUpdateStarter(
    var isQueuing: Boolean = true,
) : LibraryUpdateStarter {
    val started = mutableListOf<LibraryUpdateRequest>()
    var stops = 0
        private set

    override fun start(request: LibraryUpdateRequest): Boolean {
        started += request

        return isQueuing
    }

    override fun stop() {
        stops++
    }
}
