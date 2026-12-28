package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_MORE_TAG
import eu.kanade.tachiyomi.feature.more.components.MORE_MENU_SETTINGS_TAG
import org.junit.Test

internal class SettingsMotionTest : MotionTest() {
    @Test
    fun settings() =
        record("configuracoes") {
            step("Abrir")
            hold(300)
            tap(hasTestTag(LIBRARY_MORE_TAG))
            tap(hasTestTag(MORE_MENU_SETTINGS_TAG))

            step("Aparência")
            tap(hasText("Aparência"))
            tap(hasText("Claro"), then = 900)
            tap(hasText("Escuro"), then = 900)
            scroll(from = 0.75f, by = -0.4f)
            back()

            step("Pesquisar")
            tap(hasText("Pesquisar configurações"))
            type(hasSetTextAction(), "tema")
            back()

            for (section in SECTIONS) {
                step(section)
                tap(hasText(section))
                scroll(from = 0.75f, by = -0.4f)
                back()
            }
        }

    private companion object {
        val SECTIONS =
            listOf(
                "Biblioteca",
                "Recentes",
                "Leitura",
                "Fontes",
                "Downloads",
                "Rastreamento",
                "Backup",
                "Armazenamento",
                "Segurança",
                "Avançado",
            )
    }
}
