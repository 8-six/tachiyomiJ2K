package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExtensionUpdateCheckerTest {
    private val notifier = FakeExtensionUpdateNotifier()

    private fun input(
        available: List<AvailableExtension> = listOf(availableExtension("a")),
        isFetchFailed: Boolean = false,
    ) = ExtensionUpdateInput(
        installed = listOf(installedExtension("a")),
        available = available,
        untrustedPackages = emptySet(),
        isFetchFailed = isFetchFailed,
    )

    private fun checker(
        input: ExtensionUpdateInput,
        store: NotifiedUpdatesStore,
        notifier: ExtensionUpdateNotifier = this.notifier,
    ) = ExtensionUpdateChecker(FakeExtensionUpdateSource(input), store, notifier)

    @Test
    fun `a new update is notified and stored`() =
        runTest {
            val store = FakeNotifiedUpdatesStore()

            val result = checker(input(), store).run()

            assertEquals(ExtensionUpdateRunResult.Done, result)
            assertEquals(1, notifier.notified.size)
            assertEquals(setOf(ExtensionUpdateCheckKey("a", 6)), store.keys)
        }

    @Test
    fun `a stored update is not notified again and is not written again`() =
        runTest {
            val store = FakeNotifiedUpdatesStore(setOf(ExtensionUpdateCheckKey("a", 6)))

            checker(input(), store).run()

            assertEquals(emptyList<Any>(), notifier.notified)
            assertEquals(0, store.writes)
        }

    @Test
    fun `an update that is gone leaves the stored set`() =
        runTest {
            val store = FakeNotifiedUpdatesStore(setOf(ExtensionUpdateCheckKey("a", 6)))

            checker(input(available = listOf(availableExtension("a", versionCode = 5))), store).run()

            assertEquals(emptySet<ExtensionUpdateCheckKey>(), store.keys)
        }

    @Test
    fun `a denied notification keeps the update unannounced for the next check`() =
        runTest {
            val store = FakeNotifiedUpdatesStore()

            checker(input(), store, FakeExtensionUpdateNotifier(isAllowed = false)).run()

            assertEquals(emptySet<ExtensionUpdateCheckKey>(), store.keys)
        }

    @Test
    fun `a failed fetch asks for a retry and touches nothing`() =
        runTest {
            val store = FakeNotifiedUpdatesStore(setOf(ExtensionUpdateCheckKey("a", 6)))

            val result = checker(input(available = emptyList(), isFetchFailed = true), store).run()

            assertEquals(ExtensionUpdateRunResult.Retry, result)
            assertEquals(setOf(ExtensionUpdateCheckKey("a", 6)), store.keys)
            assertEquals(0, store.writes)
        }
}
