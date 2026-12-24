package eu.kanade.tachiyomi.data.library.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * What this process knows of library updates. Automatic and manual runs are separate WorkManager works, so the lock
 * here keeps two of them from updating the same works at once.
 */
@SingleIn(AppScope::class)
@Inject
class LibraryUpdateRunState {
    private val lock = Mutex()
    private val queued = MutableStateFlow<Set<LibraryUpdateRequest>>(emptySet())
    private val running = MutableStateFlow<LibraryUpdateRequest?>(null)
    private val heldKeys = ConcurrentHashMap<String, Set<WorkKey>>()

    val current: StateFlow<LibraryUpdateRequest?> = running.asStateFlow()

    /** Returns false when the same request already waits or runs, so a second tap queues nothing. */
    fun queue(request: LibraryUpdateRequest): Boolean {
        var isAdded = false

        if (running.value != request) {
            queued.update { requests ->
                isAdded = request !in requests
                requests + request
            }
        }

        return isAdded
    }

    fun clearQueued() {
        queued.value = emptySet()
        heldKeys.clear()
    }

    fun holdKeys(keys: Set<WorkKey>): String = UUID.randomUUID().toString().also { ticket -> heldKeys[ticket] = keys }

    fun keysOf(ticket: String): Set<WorkKey>? = heldKeys[ticket]

    fun releaseKeys(ticket: String) {
        heldKeys.remove(ticket)
    }

    /** Runs [block] alone. Without [isWaiting] it returns null at once when another run holds the lock. */
    suspend fun <T> runExclusive(
        request: LibraryUpdateRequest,
        isWaiting: Boolean,
        block: suspend () -> T,
    ): T? {
        val isLocked =
            if (isWaiting) {
                lock.lock()
                true
            } else {
                lock.tryLock()
            }

        return if (isLocked) {
            try {
                queued.update { requests -> requests - request }
                running.value = request
                block()
            } finally {
                running.value = null
                lock.unlock()
            }
        } else {
            null
        }
    }
}
