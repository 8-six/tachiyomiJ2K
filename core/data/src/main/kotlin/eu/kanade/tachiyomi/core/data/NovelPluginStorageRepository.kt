package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class NovelPluginStorageRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun get(
        pluginId: String,
        key: String,
        now: Long = clock(),
    ): String? =
        withContext(ioDispatcher) {
            if (isReserved(key)) {
                null
            } else {
                val entry =
                    queries
                        .pluginStorageEntry(plugin_id = pluginId, key = key)
                        .executeAsOneOrNull()

                when {
                    entry == null -> null
                    entry.expires > 0 && entry.expires <= now -> null
                    else -> entry.value_
                }
            }
        }

    suspend fun set(
        pluginId: String,
        key: String,
        value: String,
        expires: Long = 0,
    ) {
        if (isReserved(key)) return

        require(key.length <= MAX_KEY_CHARS) { "Storage key too long: ${key.length} chars" }
        require(value.length <= MAX_VALUE_CHARS) { "Storage value too large: ${value.length} chars" }

        withContext(ioDispatcher) {
            queries.transaction {
                val now = clock()
                val existing = queries.pluginStorageEntry(plugin_id = pluginId, key = key).executeAsOneOrNull()
                val hasCapacity =
                    existing != null ||
                        queries
                            .pluginStorageCountActive(plugin_id = pluginId, expires = now)
                            .executeAsOne() < MAX_KEYS.toLong()

                if (hasCapacity) {
                    queries.upsertPluginStorage(
                        plugin_id = pluginId,
                        key = key,
                        value_ = value,
                        expires = expires,
                    )
                }
            }
        }
    }

    suspend fun delete(
        pluginId: String,
        key: String,
    ) {
        if (isReserved(key)) return

        withContext(ioDispatcher) {
            queries.transaction {
                queries.deletePluginStorage(plugin_id = pluginId, key = key)
            }
        }
    }

    suspend fun keys(
        pluginId: String,
        now: Long = clock(),
    ): List<String> =
        withContext(ioDispatcher) {
            queries
                .pluginStorageKeys(plugin_id = pluginId, expires = now)
                .executeAsList()
                .filterNot(::isReserved)
        }

    suspend fun clear(pluginId: String) {
        withContext(ioDispatcher) {
            queries.transaction {
                queries.clearPluginStorage(plugin_id = pluginId)
            }
        }
    }

    suspend fun deleteExpired(now: Long = clock()) {
        withContext(ioDispatcher) {
            queries.transaction {
                queries.deleteExpiredPluginStorage(expires = now)
            }
        }
    }

    private fun isReserved(key: String): Boolean = key.startsWith(RESERVED_PREFIX)

    internal companion object {
        // Mirrors NovelPluginStorage in :source-novel-plugins; :core:data is JVM-only.
        const val MAX_KEY_CHARS = 1024
        const val MAX_VALUE_CHARS = 1 shl 20
        const val MAX_KEYS = 4096
        const val RESERVED_PREFIX = "\u0000"
    }
}
