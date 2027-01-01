package eu.kanade.tachiyomi.feature.manga.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import coil3.Image
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupOffer
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EditWorkSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source =
        WorkEditFields(
            title = "Blue Period",
            author = "Tsubasa Yamaguchi",
            description = "A high school student finds painting.",
            status = PublicationStatus.ONGOING.ordinal,
            genres = listOf("Drama", "Art"),
        )
    private val edit =
        WorkEditState(
            key = WorkKey(sourceId = 1L, path = "/blue"),
            current = source.copy(title = "Blue Period (edited)"),
            source = source,
            thumbnailUrl = "cover://blue",
        )
    private val offered =
        EntryLookup(
            fields = EntryLookupFields(title = "Blue Period"),
            covers =
                (1..4).map { volume ->
                    EntryCoverChoice(
                        url = "cover://$volume",
                        service = "MangaBaka",
                        width = 1_400,
                        height = 2_100,
                        type = "volume",
                        index = volume.toString(),
                        language = "ja",
                    )
                },
            offers =
                listOf(
                    EntryLookupOffer(
                        service = "MangaBaka",
                        fields =
                            EntryLookupFields(
                                title = "Blue Period",
                                author = "Yamaguchi Tsubasa",
                                description = "Yatora has everything except something he truly wants to do.",
                                status = PublicationStatus.COMPLETED.ordinal,
                                genres = listOf("Drama", "Art", "School", "Seinen"),
                            ),
                    ),
                    EntryLookupOffer(
                        service = "AniList",
                        fields = EntryLookupFields(title = "Blue Period", author = "Tsubasa Yamaguchi"),
                    ),
                ),
            failures = listOf("Kitsu"),
        )
    private val events = mutableListOf<EntryEditEvent>()

    @Test
    fun `the edit action opens the editor`() {
        show(EntryUiState(isLoading = false, title = "Blue Period"))

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Edit").performClick()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.Opened), events)
    }

    @Test
    fun `save sends the typed fields with a new genre`() {
        show(EntryUiState(isLoading = false, title = "Blue Period", edit = edit))

        composeRule.onNode(hasSetTextAction() and hasText("Blue Period (edited)")).performTextReplacement("Ao")
        typeTag("Slice of life")
        composeRule.onNodeWithContentDescription("Add tag").performScrollTo().performClick()
        openTag("Art")
        composeRule.onNodeWithText("Remove Art").performClick()
        composeRule.onNodeWithText("Save").performClick()

        val expected = source.copy(title = "Ao", genres = listOf("Drama", "Slice of life"))

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.Saved(expected)), events)
    }

    @Test
    fun `the original cover comes back when a custom one is stored or picked`() {
        show(EntryUiState(isLoading = false, edit = edit.copy(hasCustomCover = true)))

        composeRule.onNodeWithContentDescription("Reset cover").performClick()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.CoverReset), events)
    }

    @Test
    fun `the original cover is off while it is the one shown`() {
        show(EntryUiState(isLoading = false, edit = edit.copy(cover = CoverChange.Remove, hasCustomCover = true)))

        composeRule.onNodeWithContentDescription("Reset cover").assertIsNotEnabled()
    }

    @Test
    fun `the cover the carousel stops at is the one to save, and the first one is the work's own`() {
        var state by mutableStateOf(edit.copy(lookup = offered))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EditWorkSheet(
                    state = state,
                    onPickCover = {},
                    onEvent = { event ->
                        events += event

                        if (event is EntryEditEvent.CoverChosen) state = state.copy(pickedCoverUrl = event.url)
                        if (event == EntryEditEvent.CoverKept) state = state.copy(pickedCoverUrl = null)
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Volume 1, MangaBaka · JA · 1400×2100 · 2 of 5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(COVER_CAROUSEL_TAG).performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        assertEquals(listOf(EntryEditEvent.CoverChosen("cover://1"), EntryEditEvent.CoverKept), events)
    }

    @Test
    fun `a cover that fails to load gives its place back to the one there was`() {
        var state by mutableStateOf(edit.copy(lookup = offered, loadingCoverUrl = "cover://1", isCoverLoading = true))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EditWorkSheet(state = state, onPickCover = {}, onEvent = events::add)
            }
        }

        state = edit.copy(lookup = offered, coverProblem = CoverProblem.NOT_LOADED)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Original, 1 of 5").assertIsSelected()
        assertEquals(emptyList<EntryEditEvent>(), events)
    }

    @Test
    fun `syncing takes every detail the trackers have and the best cover`() {
        val lookup =
            EntryLookup(
                fields = EntryLookupFields(author = "Found", artist = "Found too"),
                covers = offered.covers,
                bestCoverUrl = "cover://2",
            )

        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = lookup)))
        composeRule.onNodeWithContentDescription("Sync details from trackers").performClick()

        assertEquals(EntryEditEvent.CoverChosen("cover://2"), events.last())

        composeRule.onNodeWithText("Save").performClick()

        val saved = (events.last() as EntryEditEvent.Saved).fields

        assertEquals("Found", saved.author)
        assertEquals("Found too", saved.artist)
        assertEquals(edit.current.title, saved.title)
    }

    @Test
    fun `syncing has nothing to do once the form says what the trackers do`() {
        val lookup = EntryLookup(fields = EntryLookupFields(author = "Found"), failures = listOf("AniList"))

        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = lookup)))
        composeRule.onNodeWithContentDescription("Sync details from trackers").performClick()
        composeRule.onNodeWithContentDescription("Sync details from trackers").assertIsNotEnabled()
    }

    @Test
    fun `when no service has anything to offer a line says so and the form stays in place`() {
        var state by mutableStateOf(edit)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) { EditWorkSheet(state = state, onPickCover = {}, onEvent = {}) }
        }

        val before = composeRule.onNodeWithText("Description").fetchSemanticsNode().positionInRoot

        state = edit.copy(lookup = EntryLookup())

        composeRule.onNodeWithText("No tracker has details for this entry").assertExists()
        composeRule.onNodeWithContentDescription("Sync details from trackers").assertDoesNotExist()
        composeRule.onNodeWithText("Compare").assertDoesNotExist()
        assertEquals(before, composeRule.onNodeWithText("Description").fetchSemanticsNode().positionInRoot)
    }

    @Test
    fun editWorkSheetNoServices() {
        showDialog(darkTheme = false, lookup = EntryLookup())
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `see all opens every cover by tracker, and picking one goes back`() {
        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = offered)))

        composeRule.onNodeWithText("See all").performClick()
        composeRule.onNodeWithText("MangaBaka").assertExists()
        composeRule.onNodeWithText("Volume 2").performClick()

        composeRule.onNodeWithTag(COVER_GALLERY_TAG).assertDoesNotExist()
        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.CoverChosen("cover://2")), events)
    }

    @Test
    fun `the status is picked from its row and can go back to the source's`() {
        show(EntryUiState(isLoading = false, edit = edit))

        composeRule.onNodeWithText("Ongoing").performScrollTo().performClick()
        composeRule.onNodeWithText("Completed").performClick()
        composeRule.onNodeWithText("Original: Ongoing", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Reset Status").performClick()
        composeRule.onNodeWithText("Original: Ongoing", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun editWorkCoverGallery() {
        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = offered, pickedCoverUrl = "cover://2")))

        composeRule.onNodeWithText("See all").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag(COVER_GALLERY_TAG).assertExists()
        captureScreenRoboImage()
    }

    @Test
    fun `a cover without a size asks for it once it shows`() {
        val lookup = EntryLookup(covers = listOf(EntryCoverChoice(url = "cover://1", service = "AniList")))

        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = lookup)))

        assertEquals(emptyList<EntryEditEvent>(), events)
        composeRule.onNodeWithText("See all").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.CoverSizeNeeded("cover://1")), events)
    }

    @Test
    fun `the carousel asks for the size of the cover it shows`() {
        val lookup = EntryLookup(covers = listOf(EntryCoverChoice(url = "cover://1", service = "AniList")))

        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = lookup, pickedCoverUrl = "cover://1")))
        composeRule.waitForIdle()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.CoverSizeNeeded("cover://1")), events)
    }

    @Test
    fun `the shown cover opens in the frame and back returns to the fields`() {
        val picture = ByteArrayOutputStream()

        Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, picture)
        show(
            EntryUiState(isLoading = false, edit = edit.copy(cover = CoverChange.Replace(picture.toByteArray()))),
        )

        composeRule.onNodeWithContentDescription("Frame the cover").performClick()
        composeRule.onNodeWithText("Crop").assertExists()
        composeRule.onNodeWithContentDescription("Back to the details").performClick()
        composeRule.onNodeWithTag(EDIT_WORK_SHEET_TAG).assertExists()
    }

    @Test
    fun `the cross of a tag removes it`() {
        show(EntryUiState(isLoading = false, edit = edit))

        composeRule.onNodeWithText("Art").performScrollTo()
        composeRule.onNodeWithTag(REMOVE_TAG_TAG + "Art", useUnmergedTree = true).performTouchInput { click() }
        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf("Drama"), (events.single() as EntryEditEvent.Saved).fields.genres)
    }

    @Test
    fun `picking a series type swaps the type tag and warns about the reading mode`() {
        show(EntryUiState(isLoading = false, edit = edit))

        composeRule.onNode(!hasSetTextAction() and hasText("Series type")).performScrollTo().performClick()
        composeRule.onNodeWithText("Manhwa").performClick()
        composeRule
            .onNodeWithText("Manhwa · Saving resets the reading mode", useUnmergedTree = true)
            .assertExists()
        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf("Drama", "Art", "Manhwa"), (events.last() as EntryEditEvent.Saved).fields.genres)
    }

    @Test
    fun `a novel has no series type`() {
        show(EntryUiState(isLoading = false, edit = edit.copy(kind = MediaKind.NOVEL)))

        composeRule.onNodeWithText("Status").assertExists()
        composeRule.onNodeWithText("Series type").assertDoesNotExist()
    }

    @Test
    fun `back in the cover grid returns to the fields`() {
        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = offered)))

        composeRule.onNodeWithText("See all").performClick()
        composeRule.onNodeWithTag(COVER_GALLERY_TAG).assertExists()
        Espresso.pressBack()

        composeRule.onNodeWithTag(COVER_GALLERY_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Edit details").assertExists()
        assertEquals(emptyList<EntryEditEvent>(), events)
    }

    @Test
    fun `a tag's menu moves it to the start`() {
        show(EntryUiState(isLoading = false, edit = edit))

        openTag("Art")
        composeRule.onNodeWithText("Move to start").performClick()
        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf("Art", "Drama"), (events.single() as EntryEditEvent.Saved).fields.genres)
    }

    @Test
    fun `an edited field names the original and goes back to it`() {
        show(EntryUiState(isLoading = false, edit = edit))

        composeRule.onNodeWithText("Original: Blue Period", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Reset Title").performClick()
        composeRule.onNodeWithText("Original: Blue Period", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.Saved(source)), events)
    }

    @Test
    fun `a tag still being typed is saved`() {
        show(EntryUiState(isLoading = false, edit = edit))
        typeTag("Seinen, art")
        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf("Drama", "Art", "Seinen"), (events.single() as EntryEditEvent.Saved).fields.genres)
    }

    @Test
    fun `a source tag left out can be used again`() {
        val trimmed = edit.copy(current = source.copy(genres = listOf("Drama")))

        show(EntryUiState(isLoading = false, edit = trimmed))
        composeRule.onNodeWithContentDescription("Add Art").performScrollTo().performClick()
        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf("Drama", "Art"), (events.single() as EntryEditEvent.Saved).fields.genres)
    }

    @Test
    fun `cancel leaves at once without changes and asks with them`() {
        show(EntryUiState(isLoading = false, edit = edit))
        composeRule.onNode(hasSetTextAction() and hasText("Blue Period (edited)")).performTextReplacement("Ao")
        composeRule.onNodeWithContentDescription("Cancel").performClick()

        assertEquals(emptyList<EntryEditEvent>(), events)

        composeRule.onNodeWithText("Keep editing").performClick()
        composeRule.onNodeWithText("Discard changes?").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cancel").performClick()
        composeRule.onNodeWithText("Discard").performClick()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.Dismissed), events)
    }

    @Test
    fun `cancel without changes just closes`() {
        show(EntryUiState(isLoading = false, edit = edit))
        composeRule.onNodeWithContentDescription("Cancel").performClick()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.Dismissed), events)
    }

    @Test
    fun `a service that failed is named and can be asked again while the fields work`() {
        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = EntryLookup(failures = listOf("MangaBaka")))))

        composeRule.onNodeWithText("Could not reach MangaBaka").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf(EntryEditEvent.LookupRetried, EntryEditEvent.Saved(edit.current)), events)
    }

    @Test
    fun `comparing takes only the details picked`() {
        val offer =
            EntryLookupOffer(
                service = "MangaBaka",
                fields = EntryLookupFields(title = "Blue Period (Baka)", author = "Yamaguchi T."),
            )

        show(EntryUiState(isLoading = false, edit = edit.copy(lookup = EntryLookup(offers = listOf(offer)))))
        composeRule.onNodeWithText("Compare (2)").performClick()
        composeRule.onNodeWithText("Yamaguchi T.").performClick()
        composeRule.onNodeWithText("Apply").performClick()
        composeRule.onNodeWithText("Save").performClick()

        val saved = (events.single() as EntryEditEvent.Saved).fields

        assertEquals("Yamaguchi T.", saved.author)
        assertEquals(edit.current.title, saved.title)
    }

    @Test
    fun `a picture in the clipboard can be pasted as the cover`() {
        val clip = ClipData("Cover", arrayOf("image/jpeg"), ClipData.Item(Uri.parse("content://clip/cover")))

        ApplicationProvider
            .getApplicationContext<Context>()
            .getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(clip)
        show(EntryUiState(isLoading = false, edit = edit))
        composeRule.onNodeWithContentDescription("Choose a picture").performClick()
        composeRule.onNodeWithText("Paste cover").performClick()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.CoverPicked("content://clip/cover")), events)
    }

    @Test
    fun `without a picture in the clipboard the image button opens the picker`() {
        var picks = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EditWorkSheet(state = edit, onPickCover = { picks++ }, onEvent = events::add)
            }
        }

        composeRule.onNodeWithContentDescription("Choose a picture").performClick()
        composeRule.onNodeWithText("Paste cover").assertDoesNotExist()
        assertEquals(1, picks)
    }

    @Test
    fun `what was typed survives a recreated screen`() {
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent {
            TachiTheme(dynamicColor = false) {
                EditWorkSheet(state = edit, onPickCover = {}, onEvent = events::add)
            }
        }

        composeRule.onNode(hasSetTextAction() and hasText("Blue Period (edited)")).performTextReplacement("Ao")
        typeTag("Seinen")
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText("Save").performClick()

        val expected = source.copy(title = "Ao", genres = listOf("Drama", "Art", "Seinen"))

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.Saved(expected)), events)
    }

    @Test
    fun `a cover over the limit shows why it was refused`() {
        show(EntryUiState(isLoading = false, edit = edit.copy(coverProblem = CoverProblem.TOO_LARGE)))

        composeRule.onNodeWithText("This picture is over 32 MiB.").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-450dpi", fontScale = 1.3f)
    fun editWorkSheetPtBrFontScale() {
        showDialog(darkTheme = false, lookup = offered, pickedCoverUrl = "cover://2")
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun editWorkSheetCovers() {
        showDialog(darkTheme = false, lookup = offered, pickedCoverUrl = "cover://2")
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun editWorkSheetCompare() {
        captureComparison(darkTheme = false)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun editWorkSheetCompareDark() {
        captureComparison(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-450dpi", fontScale = 1.3f)
    fun editWorkSheetComparePtBrFontScale() {
        captureComparison(darkTheme = false)
    }

    private fun captureComparison(darkTheme: Boolean) {
        showDialog(darkTheme = darkTheme, lookup = offered)
        composeRule
            .onNode(hasClickAction() and hasText("(5)", substring = true))
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag(COVER_CAROUSEL_TAG).assertDoesNotExist()
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun editWorkSheet() {
        showDialog(darkTheme = false)
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun editWorkSheetDark() {
        showDialog(darkTheme = true)
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun editWorkSheetPtBr() {
        showDialog(darkTheme = false, problem = CoverProblem.UNREADABLE)
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    // Rendered on its own: a dialog over a pressed screen would capture the ripple behind the scrim.
    @OptIn(ExperimentalCoilApi::class)
    private fun showDialog(
        darkTheme: Boolean,
        problem: CoverProblem? = null,
        lookup: EntryLookup? = null,
        pickedCoverUrl: String? = null,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { request -> coverOf(request.data) },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    EditWorkSheet(
                        state = edit.copy(coverProblem = problem, lookup = lookup, pickedCoverUrl = pickedCoverUrl),
                        onPickCover = {},
                        onEvent = {},
                    )
                }
            }
        }
    }

    // Each of the trackers' covers in its own color.
    private fun coverOf(data: Any): Image {
        val color = COVER_COLORS[data.toString().last().digitToIntOrNull() ?: 0]

        return Bitmap.createBitmap(10, 15, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }.asImage()
    }

    // By its label: the cross beside it removes the tag.
    private fun openTag(tag: String) {
        composeRule.onNodeWithText(tag).performScrollTo()
        composeRule.onNodeWithText(tag, useUnmergedTree = true).performTouchInput { click() }
    }

    private fun typeTag(text: String) {
        composeRule.onNodeWithText("Add tag").performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Add tag")).performScrollTo().performTextInput(text)
    }

    private fun show(state: EntryUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(state = state, actions = EntryActions(onEditEvent = events::add))
            }
        }
    }

    private companion object {
        const val COVER_COLOR = 0xFF3F6FB5.toInt()
        private val COVER_COLORS =
            listOf(0xFF3F6FB5, 0xFFB5803F, 0xFF6F6236, 0xFF2E6B4A, 0xFF8A3F6F).map(Long::toInt)
    }
}
