package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationRoutesTest {
    private val frieren = WorkKey(sourceId = 1L, path = "/frieren")
    private val dandadan = WorkKey(sourceId = 2L, path = "/dandadan")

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
    fun `a finished migration stops at the migration sources or the library`() {
        assertTrue(isMigrationOrigin(MigrationSourcesRoute))
        assertTrue(isMigrationOrigin(LibraryRoute(kind = MediaKind.MANGA)))
        assertFalse(isMigrationOrigin(BrowseRoute))
    }
}
