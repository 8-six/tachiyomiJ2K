package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExtensionUpdateCountTest {
    private val extensions =
        listOf(ExtensionState.HAS_UPDATE, ExtensionState.INSTALLED, ExtensionState.HAS_UPDATE, ExtensionState.AVAILABLE)
            .mapIndexed { index, state ->
                ExtensionInfo(id = "id$index", name = "Name", lang = "en", versionName = "1", state = state)
            }

    @Test
    fun `counts the extensions with an update once a repository was read`() {
        assertEquals(2, updateCountOf(extensions = extensions, isRepositoryRead = true))
        assertEquals(0, updateCountOf(extensions = emptyList(), isRepositoryRead = true))
    }

    @Test
    fun `leaves the stored count while no repository was read`() {
        assertNull(updateCountOf(extensions = extensions, isRepositoryRead = false))
    }
}
