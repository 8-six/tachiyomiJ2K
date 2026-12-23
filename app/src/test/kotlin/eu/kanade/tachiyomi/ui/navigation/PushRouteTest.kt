package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class PushRouteTest {
    @Test
    fun `a second push of the screen on top opens nothing`() {
        val backStack = NavBackStack<NavKey>(BrowseRoute)

        backStack.push(SourceRoute(sourceId = 1L, name = "Source"))
        backStack.push(SourceRoute(sourceId = 1L, name = "Source"))
        backStack.push(SourceRoute(sourceId = 2L, name = "Other"))

        val source = SourceRoute(sourceId = 1L, name = "Source")
        val other = SourceRoute(sourceId = 2L, name = "Other")

        assertEquals(listOf(BrowseRoute, source, other), backStack.toList())
    }
}
