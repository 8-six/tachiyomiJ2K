package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipt
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MigrationRoutesTest {
    private val frieren = WorkKey(sourceId = 1L, path = "/frieren")
    private val dandadan = WorkKey(sourceId = 2L, path = "/dandadan")
    private val frieren2 = WorkKey(sourceId = 3L, path = "/frieren")
    private val library = LibraryRoute(kind = MediaKind.MANGA)
    private val sheet = MigrationRoute(sourceId = 1L, path = "/frieren")

    @Test
    fun `no pick opens nothing`() {
        assertNull(migrationRouteFor(emptyList()))
    }

    @Test
    fun `one pick opens the single migration`() {
        assertEquals(MigrationRoute(sourceId = 1L, path = "/frieren"), migrationRouteFor(listOf(frieren)))
    }

    @Test
    fun `several picks open the batch in pick order`() {
        val route = assertInstanceOf(BatchMigrationRoute::class.java, migrationRouteFor(listOf(dandadan, frieren)))

        assertEquals(listOf(dandadan, frieren), route.keys)
    }

    @Test
    fun `the batch route survives saving`() {
        val route = BatchMigrationRoute.forWorks(listOf(frieren, dandadan))
        val saved = Json.encodeToString(BatchMigrationRoute.serializer(), route)

        assertEquals(route, Json.decodeFromString(BatchMigrationRoute.serializer(), saved))
    }

    @Test
    fun `a moved work's page gives way to the new one`() {
        val stack = NavBackStack<NavKey>(library, route(frieren), sheet)

        stack.openMigrated(receipt(MigrationMode.MOVE))

        assertEquals(listOf(frieren2), stack.drop(1).map { page -> (page as EntryRoute).key() })
    }

    @Test
    fun `a copied work's page stays under the new one`() {
        val stack = NavBackStack<NavKey>(library, route(frieren), sheet)

        stack.openMigrated(receipt(MigrationMode.COPY))

        assertEquals(listOf(frieren, frieren2), stack.drop(1).map { page -> (page as EntryRoute).key() })
    }

    @Test
    fun `a destination already open is not opened twice`() {
        val stack = NavBackStack<NavKey>(library, route(frieren2), route(frieren), sheet)

        stack.openMigrated(receipt(MigrationMode.COPY))

        assertEquals(listOf(library, route(frieren2)), stack.toList())
    }

    @Test
    fun `from a list the new page opens over it`() {
        val stack = NavBackStack<NavKey>(library, sheet)

        stack.openMigrated(receipt(MigrationMode.MOVE))

        assertEquals(library, stack.first())
        assertEquals(2, stack.size)
    }

    @Test
    fun `the library is the one the work was opened from, or its own tab`() {
        val fromLibrary = NavBackStack<NavKey>(library, route(frieren2))
        val fromBrowse = NavBackStack<NavKey>(BrowseRoute, route(frieren2))

        fromLibrary.openLibrary(MediaKind.MANGA)
        fromBrowse.openLibrary(MediaKind.NOVEL)

        assertEquals(listOf(library), fromLibrary.toList())
        assertEquals(listOf(LibraryRoute(kind = MediaKind.NOVEL)), fromBrowse.toList())
    }

    @Test
    fun `the page under the sheet is still the one shown`() {
        assertEquals(library, listOf(library, sheet).shownPage())
        assertNull(emptyList<NavKey>().shownPage())
    }

    private fun route(key: WorkKey): EntryRoute = EntryRoute(sourceId = key.sourceId, path = key.path)

    private fun receipt(mode: MigrationMode): MigrationReceipt =
        MigrationReceipt(
            source = MigrationSide(key = frieren, title = "Frieren"),
            destination = MigrationSide(key = frieren2, title = "Frieren"),
            mode = mode,
        )
}
