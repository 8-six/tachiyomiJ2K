package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class DownloadIndexStoreTest {
    private class FakeDownloadIndexPersistence(
        var payload: String? = null,
    ) : DownloadIndexPersistence {
        var loadFailures: Exception? = null
        var saveFailures: Exception? = null
        var loadCount: Int = 0
        val savedPayloads = mutableListOf<String>()

        @Synchronized override fun load(): String? {
            loadCount += 1
            loadFailures?.let { error -> throw error }

            return payload
        }

        @Synchronized override fun save(payload: String) {
            saveFailures?.let { error -> throw error }

            savedPayloads.add(payload)
            this.payload = payload
        }
    }

    @Test
    fun `loads once lazily and serializes concurrent mutations and saves`() {
        val workA = testWork(source = testSource(id = 1L, name = "A"), path = "/a", title = "A")
        val workB = testWork(source = testSource(id = 2L, name = "B"), path = "/b", title = "B")
        val persistence =
            FakeDownloadIndexPersistence(
                payload = DownloadIndexCodec.encode(mapOf(workA.key to setOf("chapter 0"))),
            )
        val store = DownloadIndexStore(persistence = persistence)

        assertEquals(0, persistence.loadCount)
        val executor = Executors.newFixedThreadPool(2)
        val start = CountDownLatch(1)
        val active = AtomicInteger()
        val maxActive = AtomicInteger()

        try {
            val futures =
                listOf(workA, workB).map { work ->
                    executor.submit {
                        start.await()

                        for (index in 1..25) {
                            store.withLockedIndex { loaded ->
                                val current = active.incrementAndGet()

                                if (current > maxActive.get()) {
                                    maxActive.set(current)
                                }

                                try {
                                    loaded.addChapter(work, "Chapter $index")
                                    store.save()
                                } finally {
                                    active.decrementAndGet()
                                }
                            }
                        }
                    }
                }

            start.countDown()
            futures.forEach { future -> future.get(10, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }

        assertEquals(1, persistence.loadCount)
        assertEquals(1, maxActive.get())
        val snapshot = store.withLockedIndex { loaded -> loaded.snapshot() }
        val expectedA = (0..25).map { index -> "chapter $index" }.toSet()
        val expectedB = (1..25).map { index -> "chapter $index" }.toSet()

        assertEquals(expectedA, snapshot.getValue(workA.key))
        assertEquals(expectedB, snapshot.getValue(workB.key))
        assertEquals(snapshot, DownloadIndexCodec.decode(checkNotNull(persistence.payload)))
    }

    @Test
    fun `missing file leaves index uninitialized and loads once`() {
        val persistence = FakeDownloadIndexPersistence()
        val warnings = mutableListOf<String>()
        val store = DownloadIndexStore(persistence = persistence, logWarning = { message, _ -> warnings.add(message) })

        store.withLockedIndex { loaded -> assertFalse(loaded.isInitialized) }
        store.withLockedIndex { loaded ->
            assertFalse(loaded.isInitialized)
            loaded.addChapter(testWork(), "Chapter 1")
        }

        store.save()

        assertEquals(1, persistence.loadCount)
        assertTrue(warnings.isEmpty())
        assertEquals(
            mapOf(testWork().key to setOf("chapter 1")),
            DownloadIndexCodec.decode(checkNotNull(persistence.payload)),
        )
    }

    @Test
    fun `corrupt file is logged and ignored`() {
        val persistence = FakeDownloadIndexPersistence(payload = "not a download index")
        val warnings = mutableListOf<String>()
        val store = DownloadIndexStore(persistence = persistence, logWarning = { message, _ -> warnings.add(message) })

        assertTrue(store.withLockedIndex { loaded -> loaded.snapshot() }.isEmpty())

        assertEquals(1, persistence.loadCount)
        assertEquals(listOf("Ignoring corrupt download index"), warnings)
    }

    @Test
    fun `corrupt index lines are logged while valid entries are kept`() {
        val work = testWork()
        val valid = DownloadIndexCodec.encode(mapOf(work.key to setOf("chapter 1")))
        val persistence = FakeDownloadIndexPersistence(payload = valid + "broken line\n")
        val warnings = mutableListOf<String>()
        val store = DownloadIndexStore(persistence = persistence, logWarning = { message, _ -> warnings.add(message) })

        assertEquals(mapOf(work.key to setOf("chapter 1")), store.withLockedIndex { loaded -> loaded.snapshot() })
        assertEquals(1, persistence.loadCount)
        assertEquals(listOf("Ignoring corrupt download index lines"), warnings)
    }

    @Test
    fun `applySnapshotChanges merges differences, keeps concurrent additions and saves only when requested`() {
        val work = testWork()
        val persistence = FakeDownloadIndexPersistence()
        val store = DownloadIndexStore(persistence = persistence)

        store.withLockedIndex { loaded ->
            loaded.addChapter(work, "a")
            loaded.addChapter(work, "b")
            loaded.addChapter(work, "concurrent")
        }

        store.applySnapshotChanges(
            before = mapOf(work.key to setOf("a", "b")),
            after = mapOf(work.key to setOf("b", "c")),
            save = false,
        )

        val expected = mapOf(work.key to setOf("b", "c", "concurrent"))

        assertTrue(persistence.savedPayloads.isEmpty())
        assertEquals(expected, store.withLockedIndex { loaded -> loaded.snapshot() })

        store.applySnapshotChanges(before = emptyMap(), after = expected, save = true)

        assertEquals(1, persistence.savedPayloads.size)
        assertEquals(expected, DownloadIndexCodec.decode(checkNotNull(persistence.payload)))
    }

    @Test
    fun `save propagates IOException from persistence`() {
        val persistence = FakeDownloadIndexPersistence()
        val failure = IOException("disk full")

        persistence.saveFailures = failure
        val store = DownloadIndexStore(persistence = persistence)
        val thrown = assertThrows<IOException> { store.save() }

        assertTrue(thrown === failure)
        assertTrue(persistence.savedPayloads.isEmpty())
    }

    @Test
    fun `unreadable file is logged and ignored`() {
        val persistence = FakeDownloadIndexPersistence()
        val warnings = mutableListOf<String>()

        persistence.loadFailures = IllegalStateException("disk unreadable")
        val store = DownloadIndexStore(persistence = persistence, logWarning = { message, _ -> warnings.add(message) })

        assertTrue(store.withLockedIndex { loaded -> loaded.snapshot() }.isEmpty())

        assertEquals(1, persistence.loadCount)
        assertEquals(listOf("Ignoring unreadable download index"), warnings)
    }
}
