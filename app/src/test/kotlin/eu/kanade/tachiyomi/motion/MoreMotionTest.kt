package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_MORE_TAG
import eu.kanade.tachiyomi.feature.more.components.MORE_MENU_INCOGNITO_TAG
import eu.kanade.tachiyomi.feature.more.components.MORE_MENU_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.more.components.MORE_MENU_STATISTICS_TAG
import org.junit.Test

internal class MoreMotionTest : MotionTest() {
    @Test
    fun statistics() =
        record("estatisticas") {
            step("Abrir")
            hold(300)
            tap(hasTestTag(LIBRARY_MORE_TAG))
            tap(hasTestTag(MORE_MENU_STATISTICS_TAG))

            step("Rolar")
            scroll(from = 0.75f, by = -0.4f)
            scroll(from = 0.75f, by = -0.4f)

            step("Detalhes")
            tap(hasContentDescription("Detalhes das estatísticas") or hasText("Detalhes das estatísticas"))
            back()
            back()
        }

    @Test
    fun about() =
        record("sobre") {
            step("Modo anônimo")
            hold(300)
            tap(hasTestTag(LIBRARY_MORE_TAG))
            tap(hasTestTag(MORE_MENU_INCOGNITO_TAG))
            tap(hasTestTag(MORE_MENU_INCOGNITO_TAG))

            step("Sobre")
            tap(hasTestTag(MORE_MENU_SETTINGS_TAG))
            scroll(from = 0.75f, by = -0.4f)
            tap(hasText("Sobre"))

            step("Licenças")
            tap(hasText("Licenças de código aberto"))
            scroll(from = 0.75f, by = -0.4f)
            back()
            back()
            back()
        }
}
