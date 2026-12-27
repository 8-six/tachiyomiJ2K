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
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesFilterRow
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.browse.state.BrowseShelf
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

    private val weeb = BrowseSource(id = 5L, name = "Weeb Central", language = "en")

    private val loaded =
        BrowseUiState(
            isLoading = false,
            pinned = listOf(mangaDex, weeb).map { source -> BrowseSourceRow(source = source, isPinned = true) },
            others =
                listOf(
                    BrowseSourceGroup(
                        section = BrowseSection.All,
                        rows =
                            listOf(
                                BrowseSourceRow(source = lector, isLastUsed = true),
                                BrowseSourceRow(source = bato),
                                BrowseSourceRow(source = novelBin),
                                BrowseSourceRow(source = local),
                            ),
                    ),
                ),
            shelves = mapOf(mangaDex.id to shelf(mangaDex), weeb.id to shelf(weeb)),
            isShowingContentTypeFilter = true,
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
                        count = 3,
                        checkedCount = 2,
                        rows =
                            listOf(
                                SourcesFilterRow(source = bato, isChecked = false),
                                SourcesFilterRow(source = mangaDex, isChecked = true),
                                SourcesFilterRow(source = novelBin, isChecked = true),
                            ),
                    ),
                    language(code = "pt-BR", count = 12, checkedCount = 12),
                    language(code = "es", count = 4),
                    language(code = "ja", count = 1),
                ),
            openLanguages = setOf("en"),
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
    fun browseNothingPinned() {
        val rows = (loaded.pinned + loaded.others.single().rows).map { row -> row.copy(isPinned = false) }

        showBrowse(
            loaded.copy(pinned = emptyList(), others = listOf(BrowseSourceGroup(BrowseSection.All, rows))),
        )
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun browseCoversLoadingAndFailed() {
        showBrowse(
            loaded.copy(
                shelves =
                    mapOf(
                        mangaDex.id to BrowseShelf(isAwaited = true),
                        weeb.id to
                            BrowseShelf(
                                failure =
                                    CatalogLoad.Failed(
                                        page = 1,
                                        message = "HTTP 403",
                                        webIssue = CatalogWebIssue.CLOUDFLARE,
                                    ),
                                webUrl = "https://weebcentral.example",
                            ),
                    ),
            ),
        )
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun browseTypedAndFiltered() {
        showBrowse(
            loaded.copy(
                query = "ma",
                contentType = SourceContentType.MANGA,
                pinned = emptyList(),
                others =
                    listOf(
                        BrowseSourceGroup(
                            section = BrowseSection.All,
                            rows = listOf(BrowseSourceRow(source = mangaDex), BrowseSourceRow(source = lector)),
                        ),
                    ),
            ),
        )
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

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun sourcesFilterPortugueseFontScale13() {
        showFilter(filter)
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
                        onGlobalSearch = {},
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

    private fun shelf(source: BrowseSource): BrowseShelf =
        BrowseShelf(
            entries =
                TITLES.mapIndexed { index, title ->
                    CatalogEntry(
                        item =
                            CatalogItem(
                                key = WorkKey(sourceId = source.id, path = "/$index"),
                                title = title,
                                kind = source.kind,
                                thumbnailUrl = ICON_URL,
                            ),
                        isInLibrary = index == 1,
                    )
                },
        )

    private fun language(
        code: String,
        count: Int,
        checkedCount: Int = 0,
    ): SourcesFilterGroup =
        SourcesFilterGroup(
            language = code,
            isEnabled = checkedCount > 0,
            count = count,
            checkedCount = checkedCount,
            rows = emptyList(),
        )

    private companion object {
        const val ICON_URL = "https://repo.example/icon/mangadex.png"
        val TITLES =
            listOf("Frieren", "The Apothecary Diaries", "Blue Period", "Vinland Saga", "Witch Hat Atelier", "Dandadan")
        const val ICON_COLOR = 0xFFE8743B.toInt()
    }
}
