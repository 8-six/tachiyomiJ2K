package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasTestTag
import eu.kanade.tachiyomi.feature.downloads.components.DOWNLOADS_MORE_TAG
import eu.kanade.tachiyomi.feature.downloads.screens.DOWNLOADS_PAUSE_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_QUEUE_TAG
import eu.kanade.tachiyomi.feature.recents.screens.RECENTS_LIST_TAG
import org.junit.Test

internal class DownloadsMotionTest : MotionTest() {
    @Test
    fun downloads() =
        record("downloads", startingTab = RECENTS_TAB) {
            step("Baixar capítulos")
            hold(300)
            swipe(target = hasTitle(ExampleWorks.tower), by = 0.5f, inside = RECENTS_LIST_TAG, then = 300)
            swipe(target = hasTitle(ExampleWorks.bell), by = 0.5f, inside = RECENTS_LIST_TAG, then = 300)
            swipe(target = hasTitle(ExampleWorks.wind), by = 0.5f, inside = RECENTS_LIST_TAG)

            step("Abrir a fila")
            tap(hasTestTag(RECENTS_QUEUE_TAG))

            step("Pausar e retomar")
            tap(hasTestTag(DOWNLOADS_PAUSE_TAG))
            tap(hasTestTag(DOWNLOADS_PAUSE_TAG), then = 1_300)

            step("Menu")
            tap(hasTestTag(DOWNLOADS_MORE_TAG))
            back()
            hold(3_000)
            back()
        }
}
