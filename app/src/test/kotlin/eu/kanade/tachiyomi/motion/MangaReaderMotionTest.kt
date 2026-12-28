package eu.kanade.tachiyomi.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.manga.screens.ENTRY_READ_BUTTON_TAG
import eu.kanade.tachiyomi.feature.reader.manga.screens.MANGA_READER_ROOT_TAG
import eu.kanade.tachiyomi.feature.reader.shared.components.READER_SETTINGS_TAG
import org.junit.Test

internal class MangaReaderMotionTest : MotionTest() {
    @Test
    fun reader() =
        record("leitor-de-manga") {
            step("Começar a ler")
            hold(300)
            tap(hasTitle(ExampleWorks.wind), inside = LIBRARY_GRID_TAG, then = 1_000)
            tap(hasTestTag(ENTRY_READ_BUTTON_TAG))
            waitFor(hasTestTag(MANGA_READER_ROOT_TAG))
            hold(1_500)

            step("Virar páginas")
            drag(from = Offset(x = 0.2f, y = 0.5f), by = Offset(x = 0.6f, y = 0f), millis = 192)
            drag(from = Offset(x = 0.2f, y = 0.5f), by = Offset(x = 0.6f, y = 0f), millis = 192)

            step("Mostrar os controles")
            tap(hasTestTag(MANGA_READER_ROOT_TAG))

            step("Barra de páginas")
            drag(from = Offset(x = 0.75f, y = 0.91f), by = Offset(x = -0.4f, y = 0f))

            step("Capítulos")
            tap(hasContentDescription("Capítulos"))
            back()
            tap(hasTestTag(MANGA_READER_ROOT_TAG))

            step("Faixa longa")
            tap(hasContentDescription("Configurações do leitor"))
            tap(hasText("Modo desta série"), inside = READER_SETTINGS_TAG)
            tap(hasText("Faixa longa"), then = 1_300)
            back()
            tap(hasTestTag(MANGA_READER_ROOT_TAG))
            scroll(from = 0.75f, by = -0.5f, then = 1_300)
            tap(hasTestTag(MANGA_READER_ROOT_TAG))

            step("Próximo capítulo")
            tap(hasContentDescription("Próximo capítulo"), then = 1_500)

            step("Voltar")
            back(then = 900)
        }
}
