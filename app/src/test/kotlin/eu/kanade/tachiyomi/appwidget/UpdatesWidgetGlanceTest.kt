package eu.kanade.tachiyomi.appwidget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasContentDescriptionEqualTo
import androidx.glance.testing.unit.hasText
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UpdatesWidgetGlanceTest {
    private fun cell(path: String) =
        UpdatesWidgetCell(key = WorkKey(sourceId = 1L, path = path), title = "Work $path", coverUrl = null)

    @Test
    fun `the locked widget shows J2K's message and no covers`() =
        runGlanceAppWidgetUnitTest {
            setContext(RuntimeEnvironment.getApplication())
            setAppWidgetSize(DpSize(width = 256.dp, height = 190.dp))

            provideComposable { UpdatesWidget(UpdatesWidgetData(UpdatesWidgetState.Locked)) }

            onNode(hasText("Widget not available when app lock is enabled")).assertExists()
            onNode(hasContentDescriptionEqualTo("Work /a")).assertDoesNotExist()
        }

    @Test
    fun `an empty list shows the empty message`() =
        runGlanceAppWidgetUnitTest {
            setContext(RuntimeEnvironment.getApplication())
            setAppWidgetSize(DpSize(width = 256.dp, height = 190.dp))

            provideComposable { UpdatesWidget(UpdatesWidgetData(UpdatesWidgetState.Covers(emptyList()))) }

            onNode(hasText("No recently read or updated series")).assertExists()
        }

    @Test
    fun `covers fill the cells that fit the widget`() =
        runGlanceAppWidgetUnitTest {
            setContext(RuntimeEnvironment.getApplication())
            // One row of two cells.
            setAppWidgetSize(DpSize(width = 130.dp, height = 100.dp))
            val cells = listOf(cell("/a"), cell("/b"), cell("/c"))

            provideComposable { UpdatesWidget(UpdatesWidgetData(UpdatesWidgetState.Covers(cells))) }

            onNode(hasContentDescriptionEqualTo("Work /a")).assertExists()
            onNode(hasContentDescriptionEqualTo("Work /b")).assertExists()
            onNode(hasContentDescriptionEqualTo("Work /c")).assertDoesNotExist()
        }
}
