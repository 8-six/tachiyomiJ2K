package eu.kanade.tachiyomi.novel.runtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// 8SIX -->

/**
 * Keeps at most [maxContexts] plugin contexts alive (least recently used goes first) and closes the ones idle for
 * [idleMillis]. Each context holds up to [NovelJsContext.MEMORY_LIMIT_BYTES] of JavaScript heap.
 */
class NovelRuntimePool(
    private val maxContexts: Int = 4,
    private val idleMillis: Long = 60_000L,
    private val factory: suspend (pluginId: String) -> NovelJsContext,
) {
    private class Entry(
        val context: Deferred<NovelJsContext>,
    ) {
        var users = 0
        var retired = false
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private val entries = LinkedHashMap<String, Entry>(8, 0.75f, true)
    private var sweeper: Job? = null

    /** Runs [block] with the plugin's context, starting it when needed. */
    suspend fun <T> use(
        pluginId: String,
        block: suspend (NovelJsContext) -> T,
    ): T {
        val entry =
            mutex.withLock {
                val existing = entries[pluginId]?.takeUnless { it.isDead() }
                (existing ?: Entry(scope.async(start = CoroutineStart.LAZY) { factory(pluginId) }).also { entries[pluginId] = it })
                    .also {
                        it.users++
                        startSweeper()
                    }
            }
        try {
            val context =
                try {
                    entry.context.await()
                } catch (e: Throwable) {
                    mutex.withLock { if (entries[pluginId] === entry) entries.remove(pluginId) }
                    throw e
                }
            return block(context)
        } finally {
            mutex.withLock {
                entry.users--
                if (entry.retired && entry.users == 0) entry.closeContext()
                trim()
            }
        }
    }

    /** Closes the plugin's context, now or when its running calls end: the plugin was updated or removed. */
    suspend fun invalidate(pluginId: String) {
        mutex.withLock {
            val entry = entries.remove(pluginId) ?: return
            entry.retired = true
            if (entry.users == 0) entry.closeContext()
        }
    }

    suspend fun closeAll() {
        mutex.withLock {
            entries.values.forEach {
                it.retired = true
                if (it.users == 0) it.closeContext()
            }
            entries.clear()
        }
    }

    suspend fun livePluginIds(): List<String> = mutex.withLock { entries.keys.toList() }

    private fun Entry.isDead() =
        context.isCompleted && (context.isCancelled || runCatching { context.getCompleted().isClosed }.getOrDefault(true))

    private fun Entry.closeContext() {
        if (context.isCompleted && !context.isCancelled) runCatching { context.getCompleted().close() } else context.cancel()
    }

    /** Called with [mutex] held. */
    private fun trim() {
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
                    mutex.withLock {
                        val now = System.currentTimeMillis()
                        entries.entries
                            .filter { (_, e) ->
                                e.users == 0 &&
                                    e.context.isCompleted &&
                                    !e.context.isCancelled &&
                                    runCatching { now - e.context.getCompleted().lastUsedMillis > idleMillis }.getOrDefault(true)
                            }.forEach { (id, e) ->
                                entries.remove(id)
                                e.closeContext()
                            }
                        if (entries.isEmpty()) sweeper = null
                    }
                    if (sweeper == null) break
                }
            }
    }
}
// 8SIX <--
