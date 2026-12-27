package eu.kanade.tachiyomi.feature.migration.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder
import eu.kanade.tachiyomi.feature.migration.components.MIGRATION_GENERIC_ICON_TAG
import eu.kanade.tachiyomi.feature.migration.overlays.MIGRATION_SORT_TAG
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceGroup
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourcesEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourcesUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MigrationSourcesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val frieren = work(sourceId = 1L, title = "Frieren")
    private val dandadan = work(sourceId = 2L, title = "Dandadan")
    private val blueLock = work(sourceId = 2L, title = "Blue Lock")

    private val loaded =
        MigrationSourcesUiState(
            isLoading = false,
            order = MigrationSourceOrder.Alphabetically,
            sources =
                listOf(
                    MigrationSourceGroup(
                        sourceId = 3L,
                        name = null,
                        savedName = "Tsuki Reader",
                        language = "",
                        works =
                            listOf("Berserk", "Monster", "Pluto", "Vagabond").map {
                                work(sourceId = 3L, title = it)
                            },
                    ),
                    MigrationSourceGroup(
                        sourceId = 4L,
                        name = "Batoto",
                        language = "en",
                        works = listOf(work(sourceId = 4L, title = "Akira")),
                        isObsolete = true,
                    ),
                    MigrationSourceGroup(
                        sourceId = 2L,
                        name = "Comick",
                        language = "en",
                        works = listOf(blueLock, dandadan),
                    ),
                    MigrationSourceGroup(sourceId = 1L, name = "MangaDex", language = "pt-BR", works = listOf(frieren)),
                ),
        )

    @Test
    fun `a source row opens its works`() {
        val events = mutableListOf<MigrationSourcesEvent>()

        show(loaded, onEvent = events::add)

        composeRule.onNodeWithText("Comick").performClick()

        assertEquals(listOf(MigrationSourcesEvent.SourceClicked(2L)), events)
    }

    @Test
    fun `migrate all takes every work of the picked source`() {
        val migrated = mutableListOf<List<WorkKey>>()

        show(loaded.copy(selectedSourceId = 2L), onMigrate = migrated::add)

        composeRule.onNodeWithTag(MIGRATION_ALL_TAG).performClick()

        assertEquals(listOf(listOf(blueLock.key, dandadan.key)), migrated)
    }

    @Test
    fun `a source with one work has no migrate all`() {
        show(loaded.copy(selectedSourceId = 1L))

        composeRule.onNodeWithTag(MIGRATION_ALL_TAG).assertDoesNotExist()
    }

    @Test
    fun `a work of the picked source migrates alone and back closes the source`() {
        val events = mutableListOf<MigrationSourcesEvent>()
        val migrated = mutableListOf<List<WorkKey>>()

        show(loaded.copy(selectedSourceId = 2L), onEvent = events::add, onMigrate = migrated::add)

        composeRule.onNodeWithTag(MIGRATION_WORKS_LIST_TAG).assertExists()
        composeRule.onNodeWithText("Dandadan").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf(listOf(dandadan.key)), migrated)
        assertEquals(listOf(MigrationSourcesEvent.SourceClosed), events)
    }

    @Test
    fun `the sources in need of another say why, under their own title`() {
        show(loaded)

        composeRule.onNodeWithText("Need another source").assertIsDisplayed()
        composeRule.onNodeWithText("4 works • source not installed").assertIsDisplayed()
        composeRule.onNodeWithText("1 work • extension abandoned").assertIsDisplayed()
        composeRule.onNodeWithText("Other sources").assertIsDisplayed()
        composeRule.onNodeWithText("2 works • English").assertIsDisplayed()
    }

    @Test
    fun `without a source in need there is no title for them`() {
        show(loaded.copy(sources = loaded.sources.filterNot(MigrationSourceGroup::isStale)))

        composeRule.onNodeWithText("Need another source").assertDoesNotExist()
    }

    @Test
    fun `a missing source shows its saved name, and the generic icon when it never had one`() {
        val works = listOf(work(sourceId = 9122L, title = "Gone"))

        show(
            MigrationSourcesUiState(
                isLoading = false,
                sources =
                    listOf(
                        MigrationSourceGroup(
                            sourceId = 9122L,
                            name = null,
                            language = "",
                            works = works,
                            savedName = "Gone Reader",
                        ),
                        MigrationSourceGroup(sourceId = 9123L, name = null, language = "", works = works),
                    ),
            ),
        )

        composeRule.onNodeWithText("Gone Reader").assertExists()
        composeRule.onNodeWithText("9123").assertExists()
        composeRule.onAllNodesWithTag(MIGRATION_GENERIC_ICON_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `the sort menu picks an order`() {
        val events = mutableListOf<MigrationSourcesEvent>()

        show(loaded, onEvent = events::add)

        composeRule.onNodeWithTag(MIGRATION_SORT_TAG).performClick()
        composeRule.onNodeWithText("Most entries").performClick()

        assertEquals(listOf(MigrationSourcesEvent.OrderSelected(MigrationSourceOrder.MostEntries)), events)
    }

    @Test
    fun `the guide button opens the J2K migration guide`() {
        val opened = mutableListOf<String>()
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                TachiTheme(dynamicColor = false) {
                    MigrationSourcesContent(
                        state = MigrationSourcesUiState(isLoading = false),
                        onEvent = {},
                        onBack = {},
                        onMigrate = {},
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Source migration guide").performClick()

        assertEquals(listOf("https://mihon.app/docs/guides/source-migration"), opened)
    }

    @Test
    fun migrationSourcesLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun loadingShowsALabel() {
        show(MigrationSourcesUiState())

        composeRule.onNodeWithContentDescription("Loading library works…").assertIsDisplayed()
    }

    @Test
    fun emptyShowsTheSharedEmptyState() {
        show(MigrationSourcesUiState(isLoading = false))

        composeRule.onNodeWithText("No library works to migrate.").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun migrationSourcesDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun migrationSourcesLargeFont() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun migrationSourcesPortuguese() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationSourceWorksLight() {
        show(loaded.copy(selectedSourceId = 2L))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun migrationSourceWorksDark() {
        show(loaded.copy(selectedSourceId = 2L), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun migrationSourceWorksLargeFont() {
        show(loaded.copy(selectedSourceId = 2L))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun migrationSourceWorksPortuguese() {
        show(loaded.copy(selectedSourceId = 2L))
        composeRule.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: MigrationSourcesUiState,
        darkTheme: Boolean = false,
        onEvent: (MigrationSourcesEvent) -> Unit = {},
        onMigrate: (List<WorkKey>) -> Unit = {},
    ) {
        // Each work has a cover of its own color, so the ones that lie over each other can be told apart.
        val covers =
            AsyncImagePreviewHandler { request ->
                val color = COVER_COLORS[request.data.hashCode().mod(COVER_COLORS.size)]

                Bitmap.createBitmap(2, 3, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }.asImage()
            }

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides covers,
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    MigrationSourcesContent(state = state, onEvent = onEvent, onBack = {}, onMigrate = onMigrate)
                }
            }
        }
    }

    private fun work(
        sourceId: Long,
        title: String,
    ): MigrationLibraryWork =
        MigrationLibraryWork(
            key = WorkKey(sourceId = sourceId, path = "/$title"),
            title = title,
            kind = MediaKind.MANGA,
            sourceName = null,
            coverUrl = "/covers/$title.png",
        )

    private companion object {
        val COVER_COLORS = listOf(0xFFE8743B, 0xFF4F7033, 0xFF5E366E, 0xFF35586E).map(Long::toInt)
    }
}
