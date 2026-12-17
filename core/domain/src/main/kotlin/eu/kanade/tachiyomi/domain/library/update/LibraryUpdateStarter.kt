package eu.kanade.tachiyomi.domain.library.update

/** Starts library updates from the UI; a request while one runs joins it, as J2K's extra manga do. */
interface LibraryUpdateStarter {
    /** Returns false when the request was dropped, for instance an automatic run while a manual one is going. */
    fun start(request: LibraryUpdateRequest = LibraryUpdateRequest()): Boolean

    fun stop()
}
