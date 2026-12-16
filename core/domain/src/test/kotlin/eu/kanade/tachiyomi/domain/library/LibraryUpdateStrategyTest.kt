package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryUpdateStrategyTest {
    @Test
    fun `stored strategy values map to ALWAYS_UPDATE and ONLY_FETCH_ONCE`() {
        assertEquals(UpdateStrategy.ALWAYS_UPDATE, UpdateStrategy.fromStored(0))
        assertEquals(UpdateStrategy.ONLY_FETCH_ONCE, UpdateStrategy.fromStored(1))
        assertEquals(UpdateStrategy.ALWAYS_UPDATE, UpdateStrategy.fromStored(99))
    }

    @Test
    fun `only always update works are eligible for library updates`() {
        assertTrue(UpdateStrategy.ALWAYS_UPDATE.isLibraryUpdateAllowed)
        assertFalse(UpdateStrategy.ONLY_FETCH_ONCE.isLibraryUpdateAllowed)
        assertEquals(
            UpdateStrategy.ONLY_FETCH_ONCE,
            LibraryDetails(updateStrategy = UpdateStrategy.ONLY_FETCH_ONCE).updateStrategy,
        )
    }
}
