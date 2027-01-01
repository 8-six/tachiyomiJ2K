package eu.kanade.tachiyomi.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_FILTER_APPLY_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_FILTER_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_LATEST_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_LAYOUT_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_PIN_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MORE_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_RESULTS_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.sourceLayoutTag
import eu.kanade.tachiyomi.feature.browse.screens.BROWSE_FILTER_TAG
import eu.kanade.tachiyomi.feature.browse.screens.BROWSE_LANGUAGES_TAG
import eu.kanade.tachiyomi.feature.browse.screens.SOURCES_FILTER_LIST_TAG
import eu.kanade.tachiyomi.feature.browse.screens.browseSourceTag
import eu.kanade.tachiyomi.feature.browse.state.SourceLayout
import org.junit.Test

internal class BrowseMotionTest : MotionTest() {
    @Test
    fun browse() =
        record("explorar", startingTab = BROWSE_TAB) {
            step("Fixar uma fonte")
            hold(300)
            longPress(hasTestTag(browseSourceTag(ExampleMangaSource.ID)))
            tap(hasTestTag(SOURCE_MENU_PIN_TAG), then = 1_300)

            step("Filtrar fontes")
            tap(hasTestTag(BROWSE_FILTER_TAG))
            back()

            step("Rolar")
            drag(from = Offset(x = 0.8f, y = 0.4f), by = Offset(x = -0.6f, y = 0f))
            scroll(from = 0.75f, by = -0.3f)
            scroll(from = 0.35f, by = 0.4f)

            step("Idiomas e fontes")
            tap(hasTestTag(BROWSE_LANGUAGES_TAG))
            tap(hasText("Português", substring = true), inside = SOURCES_FILTER_LIST_TAG)
            back()

            step("Pesquisa global")
            tap(hasTestTag(BROWSE_SEARCH_TAG))
            type(hasSetTextAction(), "vento")
            tap(hasText("Pesquisar em todas as fontes", substring = true), then = 1_300)
            back()
            back()
        }

    @Test
    fun source() =
        record("fonte", startingTab = BROWSE_TAB) {
            step("Abrir a fonte")
            hold(300)
            tap(hasTestTag(browseSourceTag(ExampleMangaSource.ID)), then = 1_300)

            step("Rolar")
            scroll(from = 0.75f, by = -0.4f)
            scroll(from = 0.35f, by = 0.3f, millis = 96)

            step("Novidades")
            tap(hasTestTag(SOURCE_LATEST_TAG), then = 1_300)

            step("Filtros")
            tap(hasTestTag(SOURCE_FILTER_TAG))
            tap(hasText("Gêneros"))
            tap(hasContentDescription("Aventura", substring = true) or hasText("Aventura"))
            tap(hasTestTag(SOURCE_FILTER_APPLY_TAG), then = 1_300)

            step("Trocar o formato")

            listOf(SourceLayout.LIST, SourceLayout.COMPACT, null).forEach { layout ->
                tap(hasTestTag(SOURCE_MORE_TAG))
                tap(hasTestTag(SOURCE_LAYOUT_TAG))
                tap(hasTestTag(sourceLayoutTag(layout)))
            }

            step("Pesquisar na fonte")
            tap(hasTestTag(SOURCE_SEARCH_TAG))
            type(hasTestTag(SOURCE_SEARCH_TAG), "vento", then = 400)
            submit(hasTestTag(SOURCE_SEARCH_TAG))
            tap(hasContentDescription("Limpar pesquisa"), then = 1_300)

            step("Adicionar à biblioteca")
            // A touch while the list still glides only stops it.
            scroll(from = 0.75f, by = -0.4f, then = 1_300)
            longPress(hasTitle(ExampleWorks.all.first { work -> !work.isFavorite }), inside = SOURCE_RESULTS_TAG)
            hold(600)
            tap(hasContentDescription("Adicionar à biblioteca"), then = 1_300)
            tap(hasText("Salvar"), then = 1_300)

            step("Voltar")
            back()
        }
}
