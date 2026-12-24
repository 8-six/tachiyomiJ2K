package eu.kanade.tachiyomi.feature.library.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import coil3.Uri as CoilUri

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-mdpi")
class LibraryCoverLoadingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val fetched = mutableListOf<String>()
    private var groupKey by mutableStateOf("first")

    // Hands out a small picture for every cover and notes which were asked for.
    @OptIn(DelicateCoilApi::class)
    @Before
    fun serveCovers() {
        val context = RuntimeEnvironment.getApplication()
        val factory =
            Fetcher.Factory<CoilUri> { uri, options, _ ->
                Fetcher {
                    fetched += uri.toString()
                    val bitmap =
                        Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)

                    ImageFetchResult(image = bitmap.asImage(), isSampled = false, dataSource = DataSource.MEMORY)
                }
            }

        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(context)
                .components { add(factory) }
                .memoryCache { MemoryCache.Builder().maxSizeBytes(100_000_000L).build() }
                .diskCachePolicy(CachePolicy.DISABLED)
                .build(),
        )
    }

    @OptIn(DelicateCoilApi::class)
    @After
    fun resetLoader() {
        SingletonImageLoader.reset()
    }

    @Test
    fun `regrouping reuses the covers already decoded`() {
        show()
        composeRule.waitForIdle()
        val before = fetched.size

        groupKey = "second"
        composeRule.waitForIdle()

        assertEquals(before, fetched.size)
    }

    private fun show() {
        val entries =
            (1..60).map { index ->
                LibraryEntryItem(
                    id = index.toLong(),
                    key = WorkKey(sourceId = 1L, path = "/$index"),
                    title = "Work $index",
                    kind = MediaKind.MANGA,
                    coverUrl = "https://covers.invalid/$index.jpg",
                )
            }

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibrarySectionsGrid(
                    model =
                        LibraryGridModel(
                            sections =
                                listOf(
                                    LibrarySection(
                                        key = LibraryGroupKey.Tag(groupKey),
                                        collapseKey = groupKey,
                                        entries = entries,
                                    ),
                                ),
                            display = LibraryDisplaySettings(),
                            coverRatios = emptyMap(),
                            isHeaderShown = false,
                        ),
                    onEntryClick = {},
                    onEvent = {},
                    modifier = Modifier.height(480.dp),
                )
            }
        }
    }
}
