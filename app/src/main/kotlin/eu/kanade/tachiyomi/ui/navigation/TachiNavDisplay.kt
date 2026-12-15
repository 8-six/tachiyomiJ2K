package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.screens.LibraryScreen
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.screens.EntryScreen
import eu.kanade.tachiyomi.feature.migration.MigrationGraph
import eu.kanade.tachiyomi.feature.migration.screens.MigrationScreen
import eu.kanade.tachiyomi.feature.reader.manga.MangaReaderGraph
import eu.kanade.tachiyomi.feature.reader.manga.screens.MangaReaderScreen
import eu.kanade.tachiyomi.feature.reader.novel.NovelReaderGraph
import eu.kanade.tachiyomi.feature.reader.novel.screens.NovelReaderScreen
import eu.kanade.tachiyomi.ui.start.StartScreen

@Composable
fun TachiNavDisplay(
    graph: AppGraph,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(StartRoute)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider = entryProvider { tachiEntries(graph = graph, backStack = backStack) },
    )
}

private fun EntryProviderScope<NavKey>.tachiEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<StartRoute> {
        StartScreen(
            viewModel = viewModel { graph.startViewModel },
            onOpenLibrary = { backStack.add(LibraryRoute) },
        )
    }

    entry<LibraryRoute> {
        LibraryScreen(
            viewModel = viewModel { (graph as LibraryGraph).libraryViewModel },
            onEntryClick = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
        )
    }

    entry<EntryRoute> { route ->
        val key = WorkKey(sourceId = route.sourceId, path = route.path)

        EntryScreen(
            viewModel = viewModel { (graph as EntryGraph).entryViewModelFactory.create(key) },
            onChapterClick = { chapterPath, kind ->
                backStack.add(readerRoute(route = route, chapterPath = chapterPath, kind = kind))
            },
            onMigrate = { backStack.add(MigrationRoute(sourceId = route.sourceId, path = route.path)) },
        )
    }

    entry<MangaReaderRoute> { route ->
        MangaReaderScreen(
            viewModel =
                viewModel {
                    (graph as MangaReaderGraph).mangaReaderViewModelFactory.create(
                        key = WorkKey(sourceId = route.sourceId, path = route.path),
                        chapterPath = route.chapterPath,
                    )
                },
        )
    }

    migrationEntry(graph = graph, backStack = backStack)

    entry<NovelReaderRoute> { route ->
        NovelReaderScreen(
            viewModel =
                viewModel {
                    (graph as NovelReaderGraph).novelReaderViewModelFactory.create(
                        key = WorkKey(sourceId = route.sourceId, path = route.path),
                        chapterPath = route.chapterPath,
                    )
                },
        )
    }
}

private fun EntryProviderScope<NavKey>.migrationEntry(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<MigrationRoute> { route ->
        MigrationScreen(
            viewModel =
                viewModel {
                    (graph as MigrationGraph).migrationViewModelFactory.create(
                        WorkKey(sourceId = route.sourceId, path = route.path),
                    )
                },
            onDone = {
                while (backStack.size > 1 && backStack.last() !is LibraryRoute) {
                    backStack.removeLastOrNull()
                }
            },
        )
    }
}

private fun readerRoute(
    route: EntryRoute,
    chapterPath: String,
    kind: MediaKind,
): NavKey =
    when (kind) {
        MediaKind.MANGA -> {
            MangaReaderRoute(sourceId = route.sourceId, path = route.path, chapterPath = chapterPath)
        }

        MediaKind.NOVEL -> {
            NovelReaderRoute(sourceId = route.sourceId, path = route.path, chapterPath = chapterPath)
        }
    }
