package eu.kanade.tachiyomi.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_FILTER_DRAWER_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_MORE_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SORT_SHEET_TAG
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import org.junit.Test

internal class LibraryMotionTest : MotionTest() {
    @Test
    fun library() =
        record("biblioteca") {
            step("Rolar a grade")
            hold(300)
            scroll(from = 0.75f, by = -0.35f)
            scroll(from = 0.4f, by = 0.35f)

            step("Recolher uma categoria")
            tap(hasText("Lendo"), inside = LIBRARY_GRID_TAG)
            tap(hasText("Lendo"), inside = LIBRARY_GRID_TAG)

            step("Seletor de categorias")
            tap(hasContentDescription("Próxima categoria"))
            tap(hasContentDescription("Categoria anterior"))
            tap(hasContentDescription("Categorias"))
            back()

            step("Ordenar")
            tap(hasContentDescription("Título", substring = true), inside = LIBRARY_GRID_TAG)
            tap(hasText("Não lido"), inside = LIBRARY_SORT_SHEET_TAG)
            tap(at = Offset(x = 0.5f, y = 0.1f))

            step("Filtros")
            tap(hasContentDescription("Filtrar"))
            tap(hasText("Em progresso"), inside = LIBRARY_FILTER_DRAWER_TAG)
            tap(hasText("Em progresso"), inside = LIBRARY_FILTER_DRAWER_TAG)
            scroll(from = 0.87f, by = -0.4f)

            step("Opções de exibição")
            tap(hasText("Opções de exibição"))
            tap(hasText("Lista"))
            tap(hasText("Confortável"))
            tap(at = Offset(x = 0.5f, y = 0.1f))

            step("Selecionar")
            longPress(hasTitle(ExampleWorks.tower), inside = LIBRARY_GRID_TAG)
            tap(hasTitle(ExampleWorks.wind), inside = LIBRARY_GRID_TAG)
            tap(hasContentDescription("Mover para categorias"))
            back()
            tap(hasContentDescription("Mais ações da seleção"))
            back()
            tap(hasContentDescription("Fechar seleção"))

            step("Pesquisar")
            tap(hasText("Pesquisar título, marcações, fonte"))
            type(hasSetTextAction(), "vento")
            back()

            step("Menu")
            tap(hasTestTag(LIBRARY_MORE_TAG))
            back()
        }

    @Test
    fun novels() =
        record("novels") {
            step("Da Biblioteca para Novels")
            hold(300)
            tap(hasTestTag(bottomNavItemTag(MainDestination.NOVELS)))

            step("Filtros")
            tap(hasContentDescription("Filtrar"))
            tap(hasText("Não iniciado"), inside = LIBRARY_FILTER_DRAWER_TAG)
            tap(hasText("Não iniciado"), inside = LIBRARY_FILTER_DRAWER_TAG)
            back()

            step("Selecionar")
            longPress(hasTitle(ExampleWorks.letters), inside = LIBRARY_GRID_TAG)
            tap(hasTitle(ExampleWorks.map), inside = LIBRARY_GRID_TAG)
            tap(hasContentDescription("Fechar seleção"))

            step("Pesquisar")
            tap(hasText("Pesquisar título, marcações, fonte"))
            type(hasSetTextAction(), "mapa")
            back()

            step("Abrir uma novel")
            tap(hasTitle(ExampleWorks.letters), inside = LIBRARY_GRID_TAG, then = 1_000)
            back()

            step("De volta à Biblioteca")
            tap(hasTestTag(bottomNavItemTag(MainDestination.LIBRARY)))
        }
}
