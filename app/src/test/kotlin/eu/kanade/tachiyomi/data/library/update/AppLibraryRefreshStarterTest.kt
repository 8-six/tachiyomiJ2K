package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import eu.kanade.tachiyomi.feature.settings.state.LibraryRefreshTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLibraryRefreshStarterTest {
    @Test
    fun `the refresh rows start a manual update with the covers or details target`() {
        val requests = mutableListOf<LibraryUpdateRequest>()
        val refresh =
            AppLibraryRefreshStarter(
                object : LibraryUpdateStarter {
                    override fun start(request: LibraryUpdateRequest): Boolean {
                        requests += request

                        return true
                    }

                    override fun stop() = Unit
                },
            )

        refresh.start(LibraryRefreshTarget.COVERS)
        refresh.start(LibraryRefreshTarget.METADATA)

        assertEquals(
            listOf(
                LibraryUpdateRequest(target = LibraryUpdateTarget.COVERS),
                LibraryUpdateRequest(target = LibraryUpdateTarget.DETAILS),
            ),
            requests,
        )
    }
}
