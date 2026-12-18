package eu.kanade.tachiyomi.feature.settings.state

/** Queues a library update for [LibraryRefreshTarget]; false when the same update already waits or runs. */
fun interface LibraryRefreshStarter {
    fun start(target: LibraryRefreshTarget): Boolean
}
