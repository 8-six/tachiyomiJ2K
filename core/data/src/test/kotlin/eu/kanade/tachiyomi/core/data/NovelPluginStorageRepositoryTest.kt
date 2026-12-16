package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NovelPluginStorageRepositoryTest {
    @Test
    fun `plugin storage stores replaces filters reserved keys and isolates plugins`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val repository =
                    NovelPluginStorageRepository(
                        database = TachiDatabase(driver),
                        ioDispatcher = dispatcher,
                    )
                val reservedKey = "${NovelPluginStorageRepository.RESERVED_PREFIX}web"

                repository.set(pluginId = "plugin-a", key = "key-1", value = "value-1")
                repository.set(pluginId = "plugin-a", key = reservedKey, value = "hidden")
                repository.set(pluginId = "plugin-b", key = "key-1", value = "other")
                val keys = repository.keys("plugin-a")
                val stored = repository.get(pluginId = "plugin-a", key = "key-1")
                val reserved = repository.get(pluginId = "plugin-a", key = reservedKey)

                repository.set(pluginId = "plugin-a", key = "key-1", value = "changed")
                val changed = repository.get(pluginId = "plugin-a", key = "key-1")

                repository.delete(pluginId = "plugin-a", key = "key-1")
                val deleted = repository.get(pluginId = "plugin-a", key = "key-1")
                val pluginBValue = repository.get(pluginId = "plugin-b", key = "key-1")
                val pluginBKeys = repository.keys("plugin-b")

                repository.set(pluginId = "plugin-a", key = "key-2", value = "two")
                repository.clear("plugin-a")

                assertEquals(listOf("key-1"), keys)
                assertEquals("value-1", stored)
                assertNull(reserved)
                assertEquals("changed", changed)
                assertNull(deleted)
                assertEquals("other", pluginBValue)
                assertEquals(listOf("key-1"), pluginBKeys)
                assertEquals(emptyList<String>(), repository.keys("plugin-a"))
            }
        }

    @Test
    fun `plugin storage expiry boundary cleanup and negative expiry follow the contract`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            var now = 1_000L

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val repository =
                    NovelPluginStorageRepository(
                        database = TachiDatabase(driver),
                        ioDispatcher = dispatcher,
                        clock = { now },
                    )

                repository.set(pluginId = "plugin-a", key = "expiring", value = "soon", expires = 2_000L)
                repository.set(pluginId = "plugin-a", key = "negative", value = "kept", expires = -5L)
                repository.set(pluginId = "plugin-a", key = "permanent", value = "stay")
                val before = repository.get(pluginId = "plugin-a", key = "expiring")
                val keysBefore = repository.keys("plugin-a", now = 1_999L)
                val keysAtExpiry = repository.keys("plugin-a", now = 2_000L)
                val atExpiry = repository.get(pluginId = "plugin-a", key = "expiring", now = 2_000L)
                val negativeGet = repository.get(pluginId = "plugin-a", key = "negative")

                now = 2_000L
                repository.deleteExpired()

                val afterCleanup = repository.get(pluginId = "plugin-a", key = "expiring", now = 0L)
                val negativeAfterCleanup = repository.get(pluginId = "plugin-a", key = "negative", now = 0L)
                val permanent = repository.get(pluginId = "plugin-a", key = "permanent")

                assertEquals("soon", before)
                assertEquals(listOf("expiring", "negative", "permanent"), keysBefore)
                assertEquals(listOf("negative", "permanent"), keysAtExpiry)
                assertNull(atExpiry)
                assertEquals("kept", negativeGet)
                assertNull(afterCleanup)
                assertEquals("kept", negativeAfterCleanup)
                assertEquals("stay", permanent)
            }
        }

    @Test
    fun `plugin storage enforces key and value length limits`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val repository =
                    NovelPluginStorageRepository(
                        database = TachiDatabase(driver),
                        ioDispatcher = dispatcher,
                    )
                val maxKey = "k".repeat(NovelPluginStorageRepository.MAX_KEY_CHARS)
                val maxValue = "v".repeat(NovelPluginStorageRepository.MAX_VALUE_CHARS)

                repository.set(pluginId = "plugin-a", key = maxKey, value = maxValue)

                assertEquals(maxValue, repository.get(pluginId = "plugin-a", key = maxKey))
                assertInvalidArgument {
                    repository.set(pluginId = "plugin-a", key = maxKey + "k", value = "value")
                }

                assertInvalidArgument {
                    repository.set(pluginId = "plugin-a", key = "small", value = maxValue + "v")
                }

                assertNull(repository.get(pluginId = "plugin-a", key = "small"))
                assertNull(repository.get(pluginId = "plugin-a", key = maxKey + "k"))
            }
        }

    @Test
    fun `plugin storage refuses new keys at max keys but updates existing keys`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val repository = NovelPluginStorageRepository(database, dispatcher)

                queries.transaction {
                    for (index in 0 until NovelPluginStorageRepository.MAX_KEYS) {
                        queries.upsertPluginStorage(
                            plugin_id = "plugin-a",
                            key = "key-$index",
                            value_ = "value-$index",
                            expires = 0L,
                        )
                    }
                }

                repository.set(pluginId = "plugin-a", key = "key-0", value = "updated")
                repository.set(pluginId = "plugin-a", key = "overflow", value = "ignored")

                assertEquals(NovelPluginStorageRepository.MAX_KEYS, repository.keys("plugin-a").size)
                assertEquals("updated", repository.get(pluginId = "plugin-a", key = "key-0"))
                assertNull(repository.get(pluginId = "plugin-a", key = "overflow"))
            }
        }

    @Test
    fun `plugin storage counts only active keys toward max keys`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val now = 5_000L

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val repository = NovelPluginStorageRepository(database, dispatcher, clock = { now })

                queries.transaction {
                    for (index in 0 until NovelPluginStorageRepository.MAX_KEYS - 1) {
                        queries.upsertPluginStorage(
                            plugin_id = "plugin-a",
                            key = "key-$index",
                            value_ = "value-$index",
                            expires = 0L,
                        )
                    }

                    queries.upsertPluginStorage(
                        plugin_id = "plugin-a",
                        key = "expired",
                        value_ = "stale",
                        expires = now,
                    )
                }

                repository.set(pluginId = "plugin-a", key = "key-0", value = "updated")
                repository.set(pluginId = "plugin-a", key = "new-key", value = "new-value")
                repository.set(pluginId = "plugin-a", key = "overflow", value = "ignored")
                val keys = repository.keys("plugin-a")

                assertEquals("updated", repository.get(pluginId = "plugin-a", key = "key-0"))
                assertEquals("new-value", repository.get(pluginId = "plugin-a", key = "new-key"))
                assertNull(repository.get(pluginId = "plugin-a", key = "overflow"))
                assertNull(repository.get(pluginId = "plugin-a", key = "expired"))
                assertEquals(NovelPluginStorageRepository.MAX_KEYS, keys.size)
                assertTrue(keys.contains("new-key"))
                assertFalse(keys.contains("expired"))
            }
        }

    private suspend fun assertInvalidArgument(block: suspend () -> Unit) {
        val failure =
            try {
                block()
                null
            } catch (error: IllegalArgumentException) {
                error
            }

        assertNotNull(failure)
    }
}
