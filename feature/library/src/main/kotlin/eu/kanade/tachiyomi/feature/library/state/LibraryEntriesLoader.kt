package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel

/**
 * Reads the library beside the event loop, so a tap never waits for the database. Reads run one at a time and arrive
 * in the order they were asked for, so an older one never lands on a newer one; requests made while one runs become a
 * single read after it.
 */
internal class LibraryEntriesLoader(
    private val library: LibraryRepository,
    private val categories: CategoryRepository,
) {
    private val requests = Channel<suspend () -> List<LibraryEntry>>(Channel.CONFLATED)

    fun request(entries: suspend () -> List<LibraryEntry>) {
        requests.trySend(entries)
    }

    /** Serves the requests until cancelled, handing each read or its failure to [deliver]. */
    suspend fun serve(deliver: suspend (Result<LibraryEntriesRead>) -> Unit) {
        for (request in requests) {
            val read =
                try {
                    Result.success(read(request()))
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (
                    @Suppress("TooGenericExceptionCaught") error: Exception, // Whatever fails shows as a failed load.
                ) {
                    Result.failure(error)
                }

            deliver(read)
        }
    }

    private suspend fun read(entries: List<LibraryEntry>): LibraryEntriesRead {
        val shared =
            sharedCategories(
                manga = categories.getLibraryCategories(MediaKind.MANGA),
                novels = categories.getLibraryCategories(MediaKind.NOVEL),
            )

        return LibraryEntriesRead(
            entries = entries.inShared(shared),
            shown = library.enrichDisplayMetadata(entries).inShared(shared),
            categories = shared,
        )
    }
}
