package eu.kanade.tachiyomi.ui.reader.chapter

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class LatestChapterRefreshTest {
    @Test
    fun `older refresh cannot replace newer result`() =
        runBlocking {
            val refresh = LatestChapterRefresh(this)
            val oldStarted = CompletableDeferred<Unit>()
            val releaseOld = CompletableDeferred<Unit>()
            val newShown = CompletableDeferred<Unit>()
            var displayed = 0

            refresh.launch {
                oldStarted.complete(Unit)
                releaseOld.await()
                displayed = 1
            }
            oldStarted.await()
            refresh.launch {
                displayed = 2
                newShown.complete(Unit)
            }
            newShown.await()
            releaseOld.complete(Unit)
            yield()

            assertEquals(2, displayed)
        }
}
