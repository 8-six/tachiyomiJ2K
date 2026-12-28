package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_KIND_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_SHOW_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_MORE_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_SWIPE_TIP_TAG
import eu.kanade.tachiyomi.feature.recents.screens.HISTORY_LIST_TAG
import eu.kanade.tachiyomi.feature.recents.screens.RECENTS_LIST_TAG
import org.junit.Test

internal class RecentsMotionTest : MotionTest() {
    @Test
    fun recents() =
        record("recentes", startingTab = RECENTS_TAB) {
            step("Fechar a dica")
            hold(300)
            tap(hasClickAction(), inside = RECENTS_SWIPE_TIP_TAG)

            step("Lançamentos previstos")
            tap(hasText("lançamentos previstos", substring = true))
            tap(hasText("lançamentos previstos", substring = true))

            step("Mostrar mais capítulos")
            tap(hasText("Mostrar mais", substring = true))

            step("Rolar")
            scroll(from = 0.75f, by = -0.4f)
            scroll(from = 0.35f, by = 0.3f, millis = 96)

            step("Deslizar para baixar")
            swipe(target = hasTitle(ExampleWorks.tower), by = 0.5f, inside = RECENTS_LIST_TAG)

            step("Deslizar para marcar como lido")
            swipe(target = hasTitle(ExampleWorks.bell), by = -0.5f, inside = RECENTS_LIST_TAG)
            tap(hasText("Desfazer"))

            step("Filtrar")
            tap(hasTestTag(RECENTS_FILTER_TAG))
            tap(hasTestTag(RECENTS_FILTER_SHOW_TAG))
            tap(hasText("Mostrar"))
            tap(hasTestTag(RECENTS_FILTER_KIND_TAG))
            tap(hasText("Novel"))
            back()
            tap(hasTestTag(RECENTS_FILTER_TAG))
            tap(hasTestTag(RECENTS_FILTER_KIND_TAG))
            tap(hasText("Tudo"))
            back()

            step("Histórico")
            tap(hasTestTag(RECENTS_MORE_TAG))
            tap(hasText("Histórico"))
            swipe(target = hasTitle(ExampleWorks.wind), by = 0.5f, inside = HISTORY_LIST_TAG)
            back()

            step("Próximos")
            tap(hasContentDescription("Próximos"))
            scroll(from = 0.7f, by = -0.3f)
            back()

            step("Pesquisar")
            tap(hasText("Pesquisar em Recentes"))
            type(hasSetTextAction(), "vento")
            tap(hasContentDescription("Limpar pesquisa"))
        }
}
