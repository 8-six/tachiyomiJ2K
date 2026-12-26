package eu.kanade.tachiyomi.feature.recents.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.LOADING_DELAY_MILLIS
import eu.kanade.tachiyomi.domain.release.PredictedRelease
import eu.kanade.tachiyomi.domain.release.ReleaseConfidence
import eu.kanade.tachiyomi.domain.release.ReleaseForecast
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.components.UPCOMING_CALENDAR_TAG
import eu.kanade.tachiyomi.feature.recents.components.calendarCornerRadius
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter
import eu.kanade.tachiyomi.feature.recents.state.UpcomingDaysBuilder
import eu.kanade.tachiyomi.feature.recents.state.UpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.UpcomingForecast
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState
import eu.kanade.tachiyomi.feature.recents.state.page
import eu.kanade.tachiyomi.feature.recents.state.toUpcomingEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class UpcomingContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val loaded =
        UpcomingUiState(
            today = TODAY,
            isLoading = false,
            hasNovels = true,
            days =
                UpcomingDaysBuilder.days(
                    forecasts =
                        listOf(
                            forecast(id = 1L, title = "Blue Period", interval = 30, "2026-12-22"),
                            forecast(
                                id = 2L,
                                title = "Frieren: Beyond Journey's End",
                                interval = 7,
                                "2026-12-23",
                                "2026-12-30",
                                "2027-01-06",
                            ),
                            forecast(id = 3L, title = "Kagurabachi", interval = 7, "2026-12-27", "2027-01-03"),
                            forecast(id = 4L, title = "One Piece", interval = 7, "2026-12-27", "2027-01-03"),
                            forecast(id = 5L, title = "Sakamoto Days", interval = 14, "2026-12-27", "2027-01-10"),
                            forecast(id = 6L, title = "Akane-banashi", interval = 7, "2026-12-27", "2027-01-03"),
                            forecast(
                                id = 7L,
                                title = "Lord of Mysteries",
                                interval = 9,
                                "2026-12-23",
                                confidence = ReleaseConfidence.ROUGH,
                                number = null,
                            ),
                        ),
                    kindFilter = RecentsKindFilter.ALL,
                    query = "",
                ),
        )

    @Test
    fun upcomingLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun upcomingDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun upcomingDaySelected() {
        show(loaded.copy(selectedDay = LocalDate.parse("2026-12-27")))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun upcomingPortuguese() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-420dpi", fontScale = 1.3f)
    fun upcomingFontScale13() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-420dpi")
    fun upcomingLandscape() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun upcomingEmpty() {
        show(UpcomingUiState(today = TODAY, isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun upcomingLoading() {
        show(UpcomingUiState(today = TODAY))
        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS + 1)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun upcomingError() {
        show(UpcomingUiState(today = TODAY, isLoading = false, hasError = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a day says its date and how many releases it has`() {
        show(loaded.copy(selectedDay = LocalDate.parse("2026-12-27")))

        composeRule.onNodeWithContentDescription("Today · Tuesday, December 22, 1 estimated release").assertExists()
        composeRule
            .onNodeWithContentDescription("Sunday, December 27, 4 estimated releases")
            .assertIsSelected()
        composeRule.onNodeWithContentDescription("Thursday, December 24").assertExists()
    }

    @Test
    fun `a day with releases is a full touch target`() {
        show(loaded)

        composeRule
            .onNodeWithContentDescription("Sunday, December 27, 4 estimated releases")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun `days and months send their events`() {
        val events = mutableListOf<UpcomingEvent>()

        show(state = loaded, onEvent = { event -> events += event })
        composeRule.onNodeWithContentDescription("Sunday, December 27, 4 estimated releases").performClick()
        composeRule.onNodeWithContentDescription("Previous month").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Next month").performClick()

        assertEquals(
            listOf(UpcomingEvent.DayClicked(LocalDate.parse("2026-12-27")), UpcomingEvent.NextMonthClicked),
            events,
        )
    }

    @Test
    fun `a selected day offers the whole month back`() {
        val events = mutableListOf<UpcomingEvent>()

        show(
            state = loaded.copy(selectedDay = LocalDate.parse("2026-12-23")),
            onEvent = { event -> events += event },
        )
        composeRule.onNodeWithText("Blue Period").assertDoesNotExist()
        composeRule.onNodeWithText("Show month").performClick()

        assertEquals(listOf(UpcomingEvent.WholeMonthClicked), events)
    }

    @Test
    fun `a row opens the details`() {
        val opened = mutableListOf<WorkKey>()

        show(state = loaded, onWorkClick = { work -> opened += work.key })
        composeRule
            .onNode(hasTestTag(UPCOMING_LIST_TAG))
            .performScrollToNode(hasText("Lord of Mysteries"))
        composeRule.onNodeWithText("Next chapter · Irregular, about every 9 days").performClick()

        assertEquals(listOf(WorkKey(sourceId = 1L, path = "/7")), opened)
    }

    @Test
    fun `a month without releases says so`() {
        show(loaded.copy(month = YearMonth.parse("2027-02")))

        composeRule.onNodeWithText("No upcoming releases").assertExists()
        composeRule.onNodeWithText("Nothing expected in February 2027").assertExists()
    }

    @Test
    fun `a selected day without releases offers the whole month back`() {
        val events = mutableListOf<UpcomingEvent>()

        show(
            state =
                loaded.copy(
                    month = YearMonth.parse("2027-02"),
                    selectedDay = LocalDate.parse("2027-02-10"),
                ),
            onEvent = { event -> events += event },
        )

        composeRule.onNodeWithText("Nothing expected in February 2027").assertExists()
        composeRule.onNodeWithText("Show month").performClick()

        assertEquals(listOf(UpcomingEvent.WholeMonthClicked), events)
    }

    @Test
    fun `without any prediction the month stays and says what is missing`() {
        show(UpcomingUiState(today = TODAY, isLoading = false))

        composeRule.onNodeWithTag(UPCOMING_CALENDAR_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("No upcoming releases").assertIsDisplayed()
        composeRule.onNodeWithText("Ongoing series in the library", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a search without results says so`() {
        show(UpcomingUiState(today = TODAY, isLoading = false, query = "nothing"))

        composeRule.onNodeWithText("No results found").assertExists()
    }

    @Test
    fun `calendar corners keep their default and follow the appearance setting`() {
        assertEquals(24.dp, calendarCornerRadius(ThemeCorners.ROUNDED))
        assertEquals(36.dp, calendarCornerRadius(ThemeCorners.MORE_ROUNDED))
        assertEquals(0.dp, calendarCornerRadius(ThemeCorners.SQUARE))
    }

    @Test
    fun `pulling down updates the library`() {
        val events = mutableListOf<UpcomingEvent>()

        show(state = loaded, onEvent = { event -> events += event })
        composeRule.onNodeWithTag(UPCOMING_LIST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertTrue(UpcomingEvent.LibraryUpdateRequested in events)
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: UpcomingUiState,
        darkTheme: Boolean = false,
        onEvent: (UpcomingEvent) -> Unit = {},
        onWorkClick: (RecentsWork) -> Unit = {},
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    RecentsPage(
                        tab = RecentsViewTab.UPCOMING,
                        state = state.page(),
                        onEvent = { event -> onEvent(event.toUpcomingEvent()) },
                        onTabSelect = {},
                        onDownloadsClick = {},
                        onOptionsClick = {},
                    ) {
                        UpcomingContent(
                            state = state,
                            onEvent = onEvent,
                            onWorkClick = onWorkClick,
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val COVER_COLOR = 0xFF5B7DB1.toInt()
        val TODAY: LocalDate = LocalDate.parse("2026-12-22")

        @Suppress("LongParameterList") // Every part of a forecast a row can show.
        fun forecast(
            id: Long,
            title: String,
            interval: Int,
            vararg dates: String,
            confidence: ReleaseConfidence = ReleaseConfidence.REGULAR,
            number: Int? = 100 + id.toInt(),
        ): UpcomingForecast =
            UpcomingForecast(
                work =
                    RecentsWork(
                        id = id,
                        key = WorkKey(sourceId = 1L, path = "/$id"),
                        title = title,
                        kind = MediaKind.MANGA,
                        coverUrl = "https://example.org/$id.jpg",
                        isFavorite = true,
                    ),
                forecast =
                    ReleaseForecast(
                        intervalDays = interval,
                        confidence = confidence,
                        releases =
                            dates.mapIndexed { index, date ->
                                PredictedRelease(date = LocalDate.parse(date), chapterNumber = number?.plus(index))
                            },
                    ),
            )
    }
}
