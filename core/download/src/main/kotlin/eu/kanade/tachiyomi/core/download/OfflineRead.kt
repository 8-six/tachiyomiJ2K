package eu.kanade.tachiyomi.core.download

sealed interface OfflineRead<out T> {
    data class Ready<T>(
        val value: T,
    ) : OfflineRead<T>

    data class Failed(
        val failure: OfflineReadFailure,
    ) : OfflineRead<Nothing>
}
