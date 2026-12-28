package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.manga.screens.ENTRY_READ_BUTTON_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_LIST_TAG
import eu.kanade.tachiyomi.feature.reader.novel.screens.NOVEL_READER_ROOT_TAG
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import org.junit.Test

internal class NovelReaderMotionTest : MotionTest() {
    @Test
    fun reader() =
        record("leitor-de-novel") {
            step("Começar a ler")
            tap(hasTestTag(bottomNavItemTag(MainDestination.NOVELS)))
            tap(hasTitle(ExampleWorks.letters), inside = LIBRARY_GRID_TAG, then = 1_000)
            tap(hasTestTag(ENTRY_READ_BUTTON_TAG))
            waitFor(hasTestTag(NOVEL_READER_ROOT_TAG))
            hold(1_500)

            step("Rolar")
            scroll(from = 0.75f, by = -0.4f, then = 1_500)

            step("Mostrar os controles")
            tap(hasTestTag(NOVEL_READER_LIST_TAG))

            step("Capítulos")
            tap(hasContentDescription("Capítulos"))
            back()
            tap(hasTestTag(NOVEL_READER_LIST_TAG))

            step("Buscar no capítulo")
            tap(hasContentDescription("Buscar no capítulo"))
            type(hasSetTextAction(), "carta")
            tap(hasContentDescription("Fechar busca"))
            tap(hasTestTag(NOVEL_READER_LIST_TAG))

            step("Configurações do leitor")
            tap(hasContentDescription("Configurações do leitor"))
            tap(hasContentDescription("Tema: Sépia"))
            scroll(from = 0.8f, by = -0.4f)
            // The first one only makes the sheet smaller again.
            back()
            back()

            step("Próximo capítulo")
            tap(hasContentDescription("Próximo capítulo"), then = 1_500)

            step("Voltar")
            back(then = 900)
        }
}
