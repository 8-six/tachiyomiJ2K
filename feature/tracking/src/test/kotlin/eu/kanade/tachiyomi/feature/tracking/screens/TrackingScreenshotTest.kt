package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackersDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackingDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class TrackingScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun trackingSheetLight() {
        sheet(sheetState)
    }

    @Test
    @Config(qualifiers = "+night")
    fun trackingSheetDark() {
        sheet(sheetState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun trackingSheetFontScale() {
        sheet(sheetState)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun trackingSheetPtBr() {
        sheet(sheetState)
    }

    @Test
    fun trackingSheetEmpty() {
        sheet(TrackingSheetUiState(isLoading = false))
    }

    @Test
    fun trackingSearchLight() {
        sheet(searchState)
    }

    @Test
    @Config(qualifiers = "+night")
    fun trackingSearchDark() {
        sheet(searchState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun trackingSearchPtBrFontScale() {
        sheet(searchState)
    }

    @Test
    fun trackingStatusDialog() {
        dialog(sheetState.copy(dialog = TrackingDialog.Status(TrackerIds.ANILIST)))
    }

    @Test
    @Config(qualifiers = "+night")
    fun trackingChaptersDialogDark() {
        dialog(sheetState.copy(dialog = TrackingDialog.Chapters(TrackerIds.ANILIST)), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun trackingRemoveDialogPtBr() {
        dialog(sheetState.copy(dialog = TrackingDialog.Remove(TrackerIds.ANILIST)))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun trackingReplaceDialogFontScale() {
        dialog(
            sheetState.copy(
                dialog = TrackingDialog.Replace(syncId = TrackerIds.ANILIST, resultIndex = 0, isPrivate = false),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun trackersLight() {
        trackers(trackersState)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-night-xhdpi")
    fun trackersDark() {
        trackers(trackersState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi", fontScale = 1.3f)
    fun trackersFontScale() {
        trackers(trackersState)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-xhdpi")
    fun trackersPtBr() {
        trackers(trackersState)
    }

    @Test
    fun trackersLoginDialog() {
        trackersDialog(trackersState.copy(dialog = TrackersDialog.Credentials(TrackerIds.KITSU)))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-night-xhdpi")
    fun trackersLoginDialogPtBrDark() {
        trackersDialog(trackersState.copy(dialog = TrackersDialog.Credentials(TrackerIds.KITSU)), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun trackersLogoutDialogFontScale() {
        trackersDialog(trackersState.copy(dialog = TrackersDialog.Logout(TrackerIds.MYANIMELIST)))
    }

    @Test
    fun trackerDetailsLight() {
        trackerDetails(trackerDetailsState)
    }

    @Test
    @Config(qualifiers = "+night")
    fun trackerDetailsDark() {
        trackerDetails(trackerDetailsState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun trackerDetailsFontScale() {
        trackerDetails(trackerDetailsState)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun trackerDetailsPtBr() {
        trackerDetails(trackerDetailsState)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-night-xhdpi")
    fun trackerDetailsFieldsDialogPtBrDark() {
        composeRule.setContent {
            TachiTheme(darkTheme = true, dynamicColor = false) {
                TrackerDetailsContent(
                    state = trackerDetailsState.copy(dialog = TrackerDetailsDialog.FIELDS),
                    onEvent = {},
                    onBack = {},
                )
            }
        }

        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    private fun trackerDetails(
        state: TrackerDetailsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                TrackerDetailsContent(state = state, onEvent = {}, onBack = {})
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    private fun sheet(
        state: TrackingSheetUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent { SheetSample(state = state, darkTheme = darkTheme) }
        composeRule.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun dialog(
        state: TrackingSheetUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent { SheetSample(state = state, darkTheme = darkTheme) }
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    private fun trackers(
        state: TrackersUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent { TrackersSample(state = state, darkTheme = darkTheme) }
        composeRule.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun trackersDialog(
        state: TrackersUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent { TrackersSample(state = state, darkTheme = darkTheme) }
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    private companion object {
        val trackerDetailsState =
            TrackerDetailsUiState(settings = TrackerDetailsSettings(fields = setOf("title", "cover", "tags")))
    }
}
