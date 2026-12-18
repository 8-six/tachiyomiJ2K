package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** J2K's "Read as book" and "Read as comic" for Local works, which lock the picked kind. */
@OptIn(ExperimentalCoroutinesApi::class)
class EntryReadAsTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the menu offers the other kind for a local work only`() {
        val local = EntryUiState(header = EntryHeader(isLocal = true))

        assertEquals(MediaKind.NOVEL, local.readAsTarget)
        assertEquals(MediaKind.MANGA, local.copy(kind = MediaKind.NOVEL).readAsTarget)
        assertNull(EntryUiState().readAsTarget)
    }

    @Test
    fun `reading as a book stores the work as a novel and locks the choice`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.ReadAs(MediaKind.NOVEL))
                advanceUntilIdle()

                val row = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

                assertEquals(MediaKind.NOVEL, viewModel.state.value.kind)
                assertEquals(MediaKind.NOVEL.name, row.kind)
                assertTrue(row.content_type_locked)
            }
        }
}
