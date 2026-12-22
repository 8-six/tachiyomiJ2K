package eu.kanade.tachiyomi.feature.browse.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesFilterRow
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class BrowseScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val mangaDex = BrowseSource(id = 1L, name = "MangaDex", language = "en", isLatestSupported = true)
    private val bato = BrowseSource(id = 2L, name = "Bato.to", language = "en", isLatestSupported = true)
    private val novelBin = BrowseSource(id = 3L, name = "NovelBin", language = "en", kind = MediaKind.NOVEL)
    private val lector = BrowseSource(id = 4L, name = "LectorManga", language = "es", isLatestSupported = true)
    private val local = BrowseSource(id = 0L, name = "Local source", language = "other", isLocal = true)

    private val loaded =
        BrowseUiState(
            isLoading = false,
            groups =
                listOf(
                    group(BrowseSection.Pinned, row(mangaDex, isPinned = true, isShowingLanguage = true)),
                    group(BrowseSection.LastUsed, row(bato, isShowingLanguage = true)),
                    group(
                        BrowseSection.Language("en"),
                        row(bato),
                        row(mangaDex, isPinned = true),
                        row(novelBin),
                    ),
                    group(BrowseSection.Language("es"), row(lector)),
                    group(BrowseSection.Language("other"), row(local)),
                ),
            isShowingContentTypeFilter = true,
            enabledLanguages = setOf("en", "es"),
            icons = mapOf(mangaDex.id to ICON_URL),
        )

    private val filter =
        SourcesFilterUiState(
            isLoading = false,
            groups =
                listOf(
                    SourcesFilterGroup(
                        language = "en",
                        isEnabled = true,
                        isAllChecked = false,
                        isAllVisible = true,
                        rows =
                            listOf(
                                SourcesFilterRow(source = bato, isChecked = false),
                                SourcesFilterRow(source = mangaDex, isChecked = true),
                                SourcesFilterRow(source = novelBin, isChecked = true),
                            ),
                    ),
                    SourcesFilterGroup(
                        language = "es",
                        isEnabled = false,
                        isAllChecked = true,
                        isAllVisible = true,
                        rows = emptyList(),
                    ),
                    SourcesFilterGroup(
                        language = "ja",
                        isEnabled = false,
                        isAllChecked = true,
                        isAllVisible = true,
                        rows = emptyList(),
                    ),
                ),
        )

    @Test
    fun browseLight() {
        showBrowse(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun browseDark() {
        showBrowse(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun browsePortuguese() {
        showBrowse(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun browseFontScale13() {
        showBrowse(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun browseEmpty() {
        showBrowse(BrowseUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun sourcesFilterLight() {
        showFilter(filter)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun sourcesFilterDark() {
        showFilter(filter, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun showBrowse(
        state: BrowseUiState,
        darkTheme: Boolean = false,
    ) {
        val icon = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(ICON_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { icon },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    BrowseContent(
                        state = state,
                        onEvent = {},
                        onSourceClick = { _, _ -> },
                        onFilterClick = {},
                        sheetPage = {},
                    )
                }
            }
        }
    }

    private fun showFilter(
        state: SourcesFilterUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                SourcesFilterContent(state = state, onEvent = {}, onBack = {})
            }
        }
    }

    private fun group(
        section: BrowseSection,
        vararg rows: BrowseSourceRow,
    ): BrowseSourceGroup = BrowseSourceGroup(section = section, rows = rows.toList())

    private fun row(
        source: BrowseSource,
        isPinned: Boolean = false,
        isShowingLanguage: Boolean = false,
    ): BrowseSourceRow = BrowseSourceRow(source = source, isPinned = isPinned, isShowingLanguage = isShowingLanguage)

    private companion object {
        const val ICON_URL = "https://repo.example/icon/mangadex.png"
        const val ICON_COLOR = 0xFFE8743B.toInt()
    }
}
