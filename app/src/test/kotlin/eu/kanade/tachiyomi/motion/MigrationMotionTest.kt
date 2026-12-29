package eu.kanade.tachiyomi.motion

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_MIGRATION_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_MORE_TAG
import eu.kanade.tachiyomi.feature.migration.screens.MIGRATION_ALL_TAG
import eu.kanade.tachiyomi.feature.migration.screens.MIGRATION_SOURCES_LIST_TAG
import eu.kanade.tachiyomi.feature.migration.screens.MIGRATION_WORKS_LIST_TAG
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import org.junit.Test

internal class MigrationMotionTest : MotionTest() {
    override val isNovelPluginInstalled: Boolean = false

    @Test
    fun migration() =
        record("migrar", startingTab = BROWSE_TAB) {
            step("Escolher a fonte")
            hold(200)
            tap(hasTestTag(bottomNavItemTag(MainDestination.EXTENSIONS)))
            tap(hasTestTag(EXTENSIONS_MORE_TAG))
            tap(hasTestTag(EXTENSIONS_MIGRATION_TAG), then = 900)
            tap(hasText("Cais Mangá"), inside = MIGRATION_SOURCES_LIST_TAG, then = 900)

            step("Uma série")
            tap(hasTitle(ExampleWorks.wind), inside = MIGRATION_WORKS_LIST_TAG, then = 2_000)
            tap(hasText("O que levar"))
            tap(hasText("O que levar"))
            tap(hasText("Copiar"))
            tap(hasText("Copiar"))
            hold(2_000)
            back()

            step("Migrar todas")
            tap(hasTestTag(MIGRATION_ALL_TAG), then = 1_300)
            tap(hasContentDescription("Iniciar"), then = 2_500)
            back()
        }
}
