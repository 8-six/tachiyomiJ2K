package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class TabLongPressTest {
    private val backStack = NavBackStack<NavKey>(LibraryRoute())
    private var updates = 0

    @Test
    fun `recents opens the download queue over its view`() {
        press(tab = MainDestination.RECENTS_GROUPED, current = MainDestination.LIBRARY)

        assertEquals(listOf(HistoryRoute, DownloadsRoute), backStack.toList())
        assertEquals(0, updates)
    }

    @Test
    fun `browse opens the extensions`() {
        press(tab = MainDestination.BROWSE, current = MainDestination.LIBRARY)

        assertEquals(listOf<NavKey>(ExtensionsRoute), backStack.toList())
    }

    @Test
    fun `the library updates and stays where it is`() {
        press(tab = MainDestination.LIBRARY, current = MainDestination.LIBRARY)

        assertEquals(listOf<NavKey>(LibraryRoute()), backStack.toList())
        assertEquals(1, updates)
    }

    @Test
    fun `a tap on the recents already shown opens the queue`() {
        val selected = mutableListOf<MainDestination>()
        val opened = mutableListOf<MainDestination>()
        val tap = { current: MainDestination ->
            current.tabTapHandler(
                onSelect = { selected += it },
                onOpenQueue = { opened += it },
            )
        }

        tap(MainDestination.HISTORY)(MainDestination.HISTORY)
        tap(MainDestination.BROWSE)(MainDestination.BROWSE)
        tap(MainDestination.LIBRARY)(MainDestination.LIBRARY)
        tap(MainDestination.LIBRARY)(MainDestination.BROWSE)

        assertEquals(listOf(MainDestination.HISTORY), opened)
        assertEquals(listOf(MainDestination.BROWSE, MainDestination.LIBRARY, MainDestination.BROWSE), selected)
    }

    private fun press(
        tab: MainDestination,
        current: MainDestination,
    ) {
        val state = MainUiState(recentsView = MainDestination.HISTORY)

        tabLongPressHandler(
            backStack = backStack,
            currentDestination = current,
            state = { state },
        ) { updates++ }(tab)
    }
}
