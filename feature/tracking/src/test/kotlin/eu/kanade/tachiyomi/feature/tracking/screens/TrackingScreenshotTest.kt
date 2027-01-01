package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.feature.tracking.components.TRACKERS_ADD_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_DATE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_MENU_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_PRIORITY_TAG
import eu.kanade.tachiyomi.feature.tracking.state.TrackDate
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackersDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackingDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackingError
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class TrackingScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun trackingSheetLight() {
        sheet(sheetState)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackingSheetDark() {
        sheet(sheetState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackingSheetFontScale() {
        sheet(sheetState)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackingSheetPtBr() {
        sheet(sheetState)
    }

    @Test
    fun trackingLinkedLight() {
        sheet(linkedState)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackingLinkedDark() {
        sheet(linkedState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackingLinkedFontScale() {
        sheet(linkedState)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-450dpi", fontScale = 0.85f)
    fun trackingLinkedPtBr() {
        sheet(linkedState)
    }

    @Test
    fun trackerDialogLight() {
        trackerDetailsDialog(TrackerDetailsDialog.TRACKER)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackerDialogDark() {
        trackerDetailsDialog(TrackerDetailsDialog.TRACKER, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackerDialogFontScale() {
        trackerDetailsDialog(TrackerDetailsDialog.TRACKER)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackerDialogPtBr() {
        trackerDetailsDialog(TrackerDetailsDialog.TRACKER)
    }

    @Test
    fun trackingSheetEmpty() {
        sheet(TrackingSheetUiState(isLoading = false))
    }

    @Test
    fun trackingSheetLoggedOut() {
        sheet(loggedOutState)
    }

    @Test
    fun trackingMenu() {
        menu(TRACKER_MENU_TAG + TrackerIds.ANILIST)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackingAddMenuPtBr() {
        menu(TRACKERS_ADD_TAG)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-night-450dpi", fontScale = 0.85f)
    fun trackingDateMenuPtBrDark() {
        menu(tag = TRACKER_DATE_TAG + TrackDate.STARTED.name + "_" + TrackerIds.ANILIST, darkTheme = true)
    }

    @Test
    fun trackingSearchLight() {
        sheet(searchState)
    }

    @Test
    fun trackingSearchEmpty() {
        sheet(searchState.copy(search = searchState.search?.copy(results = emptyList())))
    }

    @Test
    fun trackingSearchError() {
        sheet(
            searchState.copy(
                search =
                    searchState.search?.copy(
                        results = emptyList(),
                        error = TrackingError.NETWORK,
                    ),
            ),
        )
    }

    @Test
    fun trackingSearchLoading() {
        sheet(searchState.copy(search = searchState.search?.copy(isLoading = true, results = emptyList())))
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackingSearchDark() {
        sheet(pickedState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackingSearchPtBrFontScale() {
        sheet(pickedState)
    }

    @Test
    fun trackingStatusDialog() {
        dialog(sheetState.copy(dialog = TrackingDialog.Status(TrackerIds.ANILIST)))
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackingChaptersDialogDark() {
        dialog(sheetState.copy(dialog = TrackingDialog.Chapters(TrackerIds.ANILIST)), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackingRemoveDialogPtBr() {
        dialog(sheetState.copy(dialog = TrackingDialog.Remove(TrackerIds.ANILIST)))
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackingReplaceDialogFontScale() {
        dialog(
            sheetState.copy(
                dialog = TrackingDialog.Replace(syncId = TrackerIds.ANILIST, resultIndex = 0, isPrivate = false),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 0.85f)
    fun trackersLight() {
        trackers(trackersState)
    }

    @Test
    @Config(qualifiers = "w452dp-h800dp-night-xhdpi", fontScale = 0.85f)
    fun trackersDark() {
        trackers(trackersState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 1.3f)
    fun trackersFontScale() {
        trackers(trackersState)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h800dp-450dpi", fontScale = 0.85f)
    fun trackersPtBr() {
        trackers(trackersState)
    }

    @Test
    fun trackersLoginDialog() {
        trackersDialog(trackersState.copy(dialog = TrackersDialog.Credentials(TrackerIds.KITSU)))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h640dp-night-xhdpi", fontScale = 0.85f)
    fun trackersLoginDialogPtBrDark() {
        trackersDialog(trackersState.copy(dialog = TrackersDialog.Credentials(TrackerIds.KITSU)), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackersLogoutDialogFontScale() {
        trackersDialog(trackersState.copy(dialog = TrackersDialog.Logout(TrackerIds.MYANIMELIST)))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackersAniListDialogPtBr() {
        trackersDialog(trackersState.copy(dialog = TrackersDialog.Logout(TrackerIds.ANILIST)))
    }

    @Test
    fun trackerDetailsLight() {
        trackerDetails(trackerDetailsState)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackerDetailsDark() {
        trackerDetails(trackerDetailsState, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackerDetailsFontScale() {
        trackerDetails(trackerDetailsState)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackerDetailsPtBr() {
        trackerDetails(trackerDetailsState)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h640dp-night-xhdpi", fontScale = 0.85f)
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

    @Test
    fun trackerDetailsMangaBakaLight() {
        trackerDetailsMangaBaka()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackerDetailsMangaBakaDark() {
        trackerDetailsMangaBaka(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackerDetailsMangaBakaFontScale() {
        trackerDetailsMangaBaka()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackerDetailsMangaBakaPtBr() {
        trackerDetailsMangaBaka()
    }

    @Test
    fun trackerDetailsPriorityLight() {
        trackerDetailsPriority()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun trackerDetailsPriorityDark() {
        trackerDetailsPriority(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun trackerDetailsPriorityFontScale() {
        trackerDetailsPriority()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackerDetailsPriorityPtBr() {
        trackerDetailsPriority()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaBakaTitleOrderDialogPtBr() {
        trackerDetailsDialog(TrackerDetailsDialog.MANGABAKA_TITLE_ORDER)
    }

    private fun trackerDetailsPriority(darkTheme: Boolean = false) {
        trackerDetailsAt(tag = TRACKER_PRIORITY_TAG + TrackerIds.HIKKA, darkTheme = darkTheme)
    }

    private fun trackerDetailsMangaBaka(darkTheme: Boolean = false) {
        trackerDetailsAt(
            tag = TRACKER_DETAILS_ROW_TAG + TrackerDetailsSwitch.MANGABAKA_HIDE_EXPLICIT_TAGS.name,
            darkTheme = darkTheme,
        )
    }

    private fun trackerDetailsAt(
        tag: String,
        darkTheme: Boolean,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                TrackerDetailsContent(state = trackerDetailsState, onEvent = {}, onBack = {})
            }
        }

        composeRule
            .onNode(hasScrollAction())
            .performScrollToNode(hasTestTag(tag))
        composeRule.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun trackerDetailsDialog(
        dialog: TrackerDetailsDialog,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                TrackerDetailsContent(
                    state = trackerDetailsState.copy(dialog = dialog, openTracker = TrackerIds.MYANIMELIST),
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

    // A touch would leave its ripple in the image, never the same twice.
    private fun open(tag: String) {
        // An icon button's tag is on the tooltip around it.
        val tagged = hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag))

        composeRule.onNode(hasClickAction() and tagged).performSemanticsAction(SemanticsActions.OnClick)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun menu(
        tag: String,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent { SheetSample(state = sheetState, darkTheme = darkTheme) }
        open(tag)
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
        val trackerNames =
            mapOf(
                TrackerIds.MANGABAKA to "MangaBaka",
                TrackerIds.COMICK to "ComicK",
                TrackerIds.ANILIST to "AniList",
                TrackerIds.MANGA_UPDATES to "MangaUpdates",
                TrackerIds.MYANIMELIST to "MyAnimeList",
                TrackerIds.KITSU to "Kitsu",
                TrackerIds.SHIKIMORI to "Shikimori",
                TrackerIds.BANGUMI to "Bangumi",
                TrackerIds.HIKKA to "Hikka",
            ).mapKeys { (id, _) -> id.toString() }

        // AniList asked first and Kitsu turned off, as a user might set them.
        val trackers =
            TrackerDetailsSettings()
                .orderDefaults
                .getValue(TrackerDetailsOrder.TRACKERS)
                .sortedBy { it.key != TrackerIds.ANILIST.toString() }
                .map { if (it.key == TrackerIds.KITSU.toString()) it.copy(isEnabled = false) else it }

        val trackerDetailsState =
            TrackerDetailsUiState(
                settings =
                    TrackerDetailsSettings(
                        fields = setOf("title", "cover", "tags"),
                        orders = TrackerDetailsSettings().orders + (TrackerDetailsOrder.TRACKERS to trackers),
                        trackerFields = mapOf(TrackerIds.MYANIMELIST to setOf("title", "description")),
                    ),
                trackerNames = trackerNames,
            )
    }
}
