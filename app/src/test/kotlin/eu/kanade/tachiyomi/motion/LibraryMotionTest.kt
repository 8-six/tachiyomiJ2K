package eu.kanade.tachiyomi.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_FILTER_MENU_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_MORE_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_PANEL_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SORT_MENU_TAG
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import org.junit.Test

internal class LibraryMotionTest : MotionTest() {
    @Test
    fun library() =
        record("biblioteca") {
            step("Rolar")
            hold(300)
            scroll(from = 0.75f, by = -0.35f)
            scroll(from = 0.4f, by = 0.35f)

            step("Recolher uma categoria")
            tap(hasText("Lendo"), inside = LIBRARY_GRID_TAG)
            tap(hasText("Lendo"), inside = LIBRARY_GRID_TAG)

            step("Segurar no título")
            longPress(hasText("Lendo"), inside = LIBRARY_GRID_TAG)
            back()

            step("Ordenar")
            tap(hasContentDescription("Título", substring = true), inside = LIBRARY_GRID_TAG)
            tap(hasText("Não lidos"), inside = LIBRARY_SORT_MENU_TAG)
            tap(hasText("Mais"), inside = LIBRARY_SORT_MENU_TAG)
            back()

            step("Filtrar")
            tap(hasContentDescription("Filtrar"))
            tap(hasText("Novels"), inside = LIBRARY_FILTER_MENU_TAG)
            back()
            longPress(hasContentDescription("Filtrar"))

            step("Segurar numa capa")
            longPress(hasTitle(ExampleWorks.wind), inside = LIBRARY_GRID_TAG)
            tap(hasText("Baixar"))
            back()

            step("Selecionar")
            longPress(hasTitle(ExampleWorks.tower), inside = LIBRARY_GRID_TAG)
            tap(hasText("Selecionar"))
            tap(hasTitle(ExampleWorks.wind), inside = LIBRARY_GRID_TAG)
            tap(hasContentDescription("Mover para categorias"))
            back()
            tap(hasContentDescription("Mais opções"))
            back()
            tap(hasContentDescription("Fechar seleção"))

            step("Pesquisar")
            tap(hasText("Pesquisar título, marcações, fonte"))
            type(hasSetTextAction(), "vento")
            back()

            step("Painel")
            tap(hasTestTag(bottomNavItemTag(MainDestination.LIBRARY)))
            tap(hasText("Lista"), inside = LIBRARY_PANEL_TAG)
            tap(hasText("Fileira"), inside = LIBRARY_PANEL_TAG)
            tap(hasText("Grade"), inside = LIBRARY_PANEL_TAG)
            tap(hasText("Ordem, recolhidas e ir para outra"), inside = LIBRARY_PANEL_TAG)
            tap(hasText("Fileira"), inside = LIBRARY_PANEL_TAG)
            back()
            back()

            step("Menu")
            tap(hasTestTag(LIBRARY_MORE_TAG))
            back()

            step("Deslizar para Recentes")
            drag(from = Offset(x = 0.8f, y = 0.6f), by = Offset(x = -0.6f, y = 0f), then = 900)
        }
}
