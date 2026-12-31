package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryUpdateInputTest {
    private val keys = setOf(WorkKey(sourceId = 1L, path = "/a"), WorkKey(sourceId = 2L, path = "/b"))

    @Test
    fun `a request round-trips through the work input`() {
        val request =
            LibraryUpdateRequest(
                target = LibraryUpdateTarget.DETAILS,
                categoryIds = setOf(4L, 9L),
                keys = keys,
                isAutomatic = false,
            )

        assertEquals(request, request.toInputData().toLibraryUpdateRequest { null })
    }

    @Test
    fun `the default request reads back without a category or keys`() {
        val request = LibraryUpdateRequest(isAutomatic = true)

        assertEquals(request, request.toInputData().toLibraryUpdateRequest { null })
    }

    @Test
    fun `held keys are read through their ticket`() {
        val data = LibraryUpdateRequest(keys = keys).toInputData(keysTicket = "ticket")

        assertEquals(keys, data.toLibraryUpdateRequest { ticket -> keys.takeIf { ticket == "ticket" } }?.keys)
        assertNull(data.toLibraryUpdateRequest { null })
    }

    @Test
    fun `keys stay inline until they near the input limit`() {
        val many = (1..1_000).mapTo(mutableSetOf()) { index -> WorkKey(sourceId = 1L, path = "/manga/$index") }

        assertTrue(LibraryUpdateRequest(keys = keys).isKeysInline)
        assertFalse(LibraryUpdateRequest(keys = many).isKeysInline)
    }
}
