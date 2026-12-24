package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ExtensionCallTest {
    @Test
    fun `errors of the extension's own code become an exception the caller handles`() {
        for (error in listOf(NoClassDefFoundError(), NotImplementedError(), StackOverflowError())) {
            assertThrows<BrokenExtensionException> { extensionCall { throw error } }
        }
    }

    @Test
    fun `a timeout of the extension fails its call and does not cancel the caller`() =
        runTest {
            assertThrows<BrokenExtensionException> { extensionCall { withTimeout(1) { delay(1_000) } } }
        }

    @Test
    fun `a cancelled call and an error of the app pass through`() {
        assertThrows<CancellationException> { extensionCall { throw CancellationException("closed") } }
        assertThrows<OutOfMemoryError> { extensionCall { throw OutOfMemoryError() } }
    }
}
