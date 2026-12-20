package eu.kanade.tachiyomi.feature.library.duplicates

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LARGE_FONT = 1.3f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class DuplicatesScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state =
        DuplicatesUiState(
            isLoading = false,
            groups =
                listOf(
                    DuplicateGroup(
                        listOf(
                            entry(sourceId = 1L, path = "/a", title = "Berserk", sourceName = "MangaDex", unread = 3),
                            entry(sourceId = 2L, path = "/b", title = "berserk", sourceName = "Comick", unread = 0),
                            entry(sourceId = 3L, path = "/c", title = "Berserk", sourceName = "Bato", unread = 12),
                        ),
                    ),
                    DuplicateGroup(
                        listOf(
                            entry(sourceId = 1L, path = "/f", title = "Frieren", sourceName = "MangaDex", unread = 1),
                            entry(sourceId = 2L, path = "/g", title = "Frieren", sourceName = "Comick", unread = 0),
                        ),
                    ),
                ),
        )

    @Test
    fun duplicatesLight() = capture()

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun duplicatesDark() = capture(darkTheme = true)

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun duplicatesPortuguese() = capture()

    @Test
    fun duplicatesLargeFont() = capture(fontScale = LARGE_FONT)

    @Test
    fun duplicatesEmpty() = capture(state = DuplicatesUiState(isLoading = false))

    private fun capture(
        state: DuplicatesUiState = this.state,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    DuplicatesContent(state = state, onEntryClick = {}, onMigrate = {}, onBack = {})
                }
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    private fun entry(
        sourceId: Long,
        path: String,
        title: String,
        sourceName: String,
        unread: Int,
    ) = DuplicateEntry(
        key = WorkKey(sourceId = sourceId, path = path),
        title = title,
        sourceName = sourceName,
        coverUrl = null,
        unreadCount = unread,
    )
}
