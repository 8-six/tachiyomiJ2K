package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.core.ui.components.DRAWER_STRIP_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_CATALOGUE_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_FILTER_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_LIST_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_MORE_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_SHEET_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_TRUST_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.extensions.components.REPO_ADD_TAG
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import org.junit.Test

internal class ExtensionsMotionTest : MotionTest() {
    override val isNovelPluginInstalled: Boolean = false

    @Test
    fun extensions() {
        extensions.installUntrusted()

        record("extensoes", startingTab = BROWSE_TAB) {
            step("Extensões")
            hold(200)
            tap(hasTestTag(bottomNavItemTag(MainDestination.EXTENSIONS)))

            step("Repositórios")
            tap(hasTestTag(REPO_ADD_TAG))
            back()

            step("Confiar em uma extensão")
            tap(hasText("Confiar"), inside = EXTENSIONS_LIST_TAG)
            tap(hasTestTag(EXTENSION_TRUST_CONFIRM_TAG), then = 1_000)

            step("Gaveta de instalar")
            tap(hasTestTag(DRAWER_STRIP_TAG))
            tap(hasText("Inglês"), inside = EXTENSIONS_CATALOGUE_TAG)
            tap(hasText("Inglês"), inside = EXTENSIONS_CATALOGUE_TAG)
            back()

            step("Detalhes da extensão")
            tap(hasContentDescription("Opções de Porto Scans"), inside = EXTENSIONS_LIST_TAG)
            tap(hasText("Modo anônimo"), inside = EXTENSION_SHEET_TAG)
            back()

            step("Filtrar e ordenar")
            tap(hasTestTag(EXTENSIONS_FILTER_TAG))
            back()

            step("Pesquisar")
            tap(hasText("Pesquisar extensões"))
            type(hasSetTextAction(), "ga")
            back()

            step("Menu")
            tap(hasTestTag(EXTENSIONS_MORE_TAG))
            back()
        }
    }
}
