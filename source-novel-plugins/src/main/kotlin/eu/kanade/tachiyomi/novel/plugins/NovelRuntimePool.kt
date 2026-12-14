package eu.kanade.tachiyomi.novel.plugins

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Keeps at most [maxContexts] plugin contexts alive (least recently used goes first) and closes the ones idle for
 * [idleMillis]. Each context holds up to [NovelJsContext.MEMORY_LIMIT_BYTES] of JavaScript heap.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NovelRuntimePool(
    private val maxContexts: Int = 4,
    private val idleMillis: Long = 60_000L,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val factory: suspend (pluginId: String) -> NovelJsContext,
) {
    // Mutable usage counters are guarded by the pool mutex.
    @Suppress("DataClassShouldBeImmutable")
    private data class Entry(
        val context: Deferred<NovelJsContext>,
        var users: Int = 0,
        var isRetired: Boolean = false,
    )

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mutex = Mutex()
    private val entries = LinkedHashMap<String, Entry>(8, 0.75f, true)
    private var sweeper: Job? = null

    init {
        require(maxContexts >= 1) { "maxContexts must be >= 1, was $maxContexts" }
        require(idleMillis > 0) { "idleMillis must be > 0, was $idleMillis" }
    }

    // Plugin factories can fail with any exception and the pool owns the context returned by awaitContext.

    /** Runs [block] with the plugin's context, starting it when needed. */
    @Suppress("MissingUseCall", "TooGenericExceptionCaught")
    suspend fun <T> use(
        pluginId: String,
        block: suspend (NovelJsContext) -> T,
    ): T {
        val entry =
            mutex.withLock {
                val existing = entries[pluginId]?.takeUnless { it.isDead() }
                val selected =
                    existing
                        ?: Entry(scope.async(start = CoroutineStart.LAZY) { factory(pluginId) }).also {
                            entries[pluginId] = it
                        }

                selected.users++
                startSweeper()
                selected
            }

        try {
            return block(awaitContext(pluginId, entry))
        } finally {
            withContext(NonCancellable) {
                mutex.withLock {
                    entry.users--

                    if (entry.isRetired && entry.users == 0) entry.closeContext()
                    trimLocked()
                }
            }
        }
    }

    /** Closes the plugin's context, now or when its running calls end: the plugin was updated or removed. */
    suspend fun invalidate(pluginId: String) {
        mutex.withLock {
            val entry = entries.remove(pluginId)

            if (entry != null) {
                entry.isRetired = true

                if (entry.users == 0) entry.closeContext()
            }
        }
    }

    suspend fun closeAll() {
        mutex.withLock {
            entries.values.forEach { entry ->
                entry.isRetired = true

                if (entry.users == 0) entry.closeContext()
            }

            entries.clear()
            sweeper?.cancel()
            sweeper = null
        }
    }

    suspend fun livePluginIds(): List<String> = mutex.withLock { entries.keys.toList() }

    private suspend fun awaitContext(
        pluginId: String,
        entry: Entry,
    ): NovelJsContext {
        var isStarted = false

        try {
            val context = entry.context.await()

            isStarted = true

            return context
        } finally {
            if (!isStarted) {
                withContext(NonCancellable) { retire(pluginId, entry) }
            }
        }
    }

    private suspend fun retire(
        pluginId: String,
        entry: Entry,
    ) {
        mutex.withLock {
            entry.isRetired = true

            if (entries[pluginId] === entry) entries.remove(pluginId)
        }
    }

    private fun Entry.isDead(): Boolean {
        val deferred = context

        return deferred.isCompleted &&
            (
                deferred.isCancelled ||
                    deferred.getCompletionExceptionOrNull() != null ||
                    deferred.getCompleted().isClosed
            )
    }

    private fun Entry.closeContext() {
        val deferred = context

        if (deferred.isCompleted && !deferred.isCancelled && deferred.getCompletionExceptionOrNull() == null) {
            deferred.getCompleted().close()
        } else {
            deferred.cancel()
        }
    }

    private fun trimLocked() {
        while (entries.size > maxContexts) {
            val (id, eldest) = entries.entries.firstOrNull { it.value.users == 0 }?.toPair() ?: return

            entries.remove(id)
            eldest.closeContext()
        }
    }

    private fun startSweeper() {
        if (sweeper?.isActive == true) return
        sweeper =
            scope.launch {
                while (isActive) {
                    delay(idleMillis / 2)
                    val isEmpty =
                        mutex.withLock {
                            val now = System.currentTimeMillis()
                            val idle =
                                entries.entries.filter { (_, entry) ->
                                    val deferred = entry.context

                                    entry.users == 0 &&
                                        deferred.isCompleted &&
                                        !deferred.isCancelled &&
                                        deferred.getCompletionExceptionOrNull() == null &&
                                        now - deferred.getCompleted().lastUsedMillis > idleMillis
                                }

                            for ((id, entry) in idle) {
                                entries.remove(id)
                                entry.closeContext()
                            }

                            entries.isEmpty()
                        }

                    if (isEmpty) break
                }
            }
    }
}
