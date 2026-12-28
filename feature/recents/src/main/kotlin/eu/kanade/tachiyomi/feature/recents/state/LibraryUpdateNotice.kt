package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter

/** Starts a manual library update and says whether this call started it or one was already running. */
internal fun LibraryUpdateStarter.requestLibraryUpdate(): RecentsLibraryNotice =
    if (start(LibraryUpdateRequest())) RecentsLibraryNotice.STARTED else RecentsLibraryNotice.ALREADY_RUNNING
