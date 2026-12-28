package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_DESCRIPTION_TOGGLE_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_FAVORITE_BUTTON_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_TRACKING_BUTTON_TAG
import eu.kanade.tachiyomi.feature.manga.screens.ENTRY_CHAPTERS_TAG
import eu.kanade.tachiyomi.feature.manga.screens.ENTRY_FILTER_BUTTON_TAG
import org.junit.Test

internal class EntryMotionTest : MotionTest() {
    @Test
    fun entry() =
        record("obra") {
            step("Abrir da Biblioteca")
            hold(300)
            tap(hasTitle(ExampleWorks.wind), inside = LIBRARY_GRID_TAG, then = 1_000)

            step("Descrição")
            tap(hasTestTag(ENTRY_DESCRIPTION_TOGGLE_TAG))
            tap(hasTestTag(ENTRY_DESCRIPTION_TOGGLE_TAG))

            step("Capa")
            tap(hasTestTag(ENTRY_COVER_TAG), then = 900)
            back(then = 900)

            step("Na biblioteca")
            tap(hasTestTag(ENTRY_FAVORITE_BUTTON_TAG))
            back()

            step("Rastreamento")
            tap(hasTestTag(ENTRY_TRACKING_BUTTON_TAG))
            back()

            step("Filtrar e ordenar")
            tap(hasTestTag(ENTRY_FILTER_BUTTON_TAG))
            tap(hasText("Na lista"))
            tap(hasText("Na lista"))
            back()

            step("Deslizar um capítulo")
            swipe(hasText("Capítulo 41", substring = true), by = -0.5f, inside = ENTRY_CHAPTERS_TAG)
            swipe(hasText("Capítulo 40", substring = true), by = 0.5f, inside = ENTRY_CHAPTERS_TAG)

            step("Selecionar capítulos")
            longPress(hasText("Capítulo 39", substring = true), inside = ENTRY_CHAPTERS_TAG)
            tap(hasText("Capítulo 38", substring = true), inside = ENTRY_CHAPTERS_TAG)
            tap(hasContentDescription("Marcar como lido"))

            step("Rolar")
            scroll(from = 0.75f, by = -0.4f)

            step("Menu")
            tap(hasContentDescription("Mais opções"))
            tap(hasText("Editar"))
            back()

            step("Voltar")
            back(then = 900)
        }
}
