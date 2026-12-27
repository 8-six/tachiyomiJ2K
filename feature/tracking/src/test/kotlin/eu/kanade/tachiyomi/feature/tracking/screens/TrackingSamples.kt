package eu.kanade.tachiyomi.feature.tracking.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.feature.tracking.components.TrackingSheetActions
import eu.kanade.tachiyomi.feature.tracking.overlays.TrackingSheetDialog
import eu.kanade.tachiyomi.feature.tracking.state.StatusOption
import eu.kanade.tachiyomi.feature.tracking.state.TrackSearchResult
import eu.kanade.tachiyomi.feature.tracking.state.TrackSearchState
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerAccount
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginKind
import eu.kanade.tachiyomi.feature.tracking.state.TrackersEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackingProgressSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState

/** Noon UTC, so the date reads the same in every zone a test machine may use. */
internal const val STARTED_AT = 1_699_963_200_000L
internal const val SUGGESTED_FINISH = 1_701_000_000_000L

internal val linkedEntry =
    TrackedEntry(
        title = "Blue Period",
        url = "https://anilist.co/manga/101",
        status = TrackStatusLabel.READING,
        lastChapterRead = 12,
        totalChapters = 60,
        score = "8",
        scoreIndex = 8,
        startedAt = STARTED_AT,
        finishedAt = 0L,
        finishSuggestion = SUGGESTED_FINISH,
        isPrivate = true,
    )

internal val linkedItem =
    TrackerItem(
        syncId = TrackerIds.ANILIST,
        name = "AniList",
        isLogged = true,
        isEnhanced = false,
        entry = linkedEntry,
        statuses =
            listOf(
                StatusOption(value = 1, label = TrackStatusLabel.READING),
                StatusOption(value = 2, label = TrackStatusLabel.COMPLETED),
                StatusOption(value = 3, label = TrackStatusLabel.PLAN_TO_READ),
                StatusOption(value = 4, label = TrackStatusLabel.DROPPED),
            ),
        scores = (0..10).map(Int::toString),
        isPrivateSupported = true,
        hasReadingDates = true,
        isRemovableFromService = true,
    )

internal val unlinkedItem =
    TrackerItem(
        syncId = TrackerIds.MYANIMELIST,
        name = "MyAnimeList",
        isLogged = true,
        isEnhanced = false,
        isPrivateSupported = true,
    )

internal val loggedOutItem =
    TrackerItem(syncId = TrackerIds.KITSU, name = "Kitsu", isLogged = false, isEnhanced = false)

internal val sheetState =
    TrackingSheetUiState(isLoading = false, items = listOf(linkedItem, unlinkedItem, loggedOutItem))

/** Three linked trackers: a long title and status, one tracker without a total and one that keeps no score. */
internal val linkedState =
    sheetState.copy(
        items =
            listOf(
                linkedItem,
                linkedItem.copy(
                    syncId = TrackerIds.MYANIMELIST,
                    name = "MyAnimeList",
                    entry =
                        linkedEntry.copy(
                            title = "Blue Period: The Whole Story of a Painter Who Started Late",
                            status = TrackStatusLabel.CURRENTLY_READING,
                            lastChapterRead = 1120,
                            totalChapters = 1180,
                            score = "10",
                        ),
                ),
                linkedItem.copy(
                    syncId = TrackerIds.KOMGA,
                    name = "Komga",
                    scores = emptyList(),
                    hasReadingDates = false,
                    entry = linkedEntry.copy(status = TrackStatusLabel.UNREAD, lastChapterRead = 0, totalChapters = 0),
                ),
                loggedOutItem,
            ),
    )

/** Nobody logged in: every tracker offers its login. */
internal val loggedOutState =
    sheetState.copy(
        items =
            listOf(
                loggedOutItem,
                loggedOutItem.copy(syncId = TrackerIds.ANILIST, name = "AniList"),
                loggedOutItem.copy(syncId = TrackerIds.MYANIMELIST, name = "MyAnimeList"),
            ),
    )

internal val searchState =
    sheetState.copy(
        search =
            TrackSearchState(
                syncId = TrackerIds.MYANIMELIST,
                query = "Blue Period",
                isPrivateSupported = true,
                linkedUrl = "https://myanimelist.net/manga/2",
                results =
                    listOf(
                        TrackSearchResult(
                            title = "Blue Period",
                            url = "https://myanimelist.net/manga/1",
                            coverUrl = "https://example.org/blue.jpg",
                            summary = "Yatora finds painting and aims for the hardest art school in Japan.",
                            publishingStatus = "Publishing",
                            publishingType = "Manga",
                            startDate = "2017",
                        ),
                        TrackSearchResult(
                            title = "Blue Period: Official Guide",
                            url = "https://myanimelist.net/manga/2",
                            publishingType = "One-shot",
                        ),
                    ),
            ),
    )

internal val pickedState = searchState.copy(search = searchState.search?.copy(pickedIndex = 0))

internal val trackersState =
    TrackersUiState(
        progress = TrackingProgressSettings(),
        services =
            listOf(
                TrackerAccount(
                    syncId = TrackerIds.MYANIMELIST,
                    name = "MyAnimeList",
                    loginKind = TrackerLoginKind.BROWSER,
                    isLogged = true,
                    username = "reader",
                ),
                TrackerAccount(
                    syncId = TrackerIds.ANILIST,
                    name = "AniList",
                    loginKind = TrackerLoginKind.BROWSER,
                    isLogged = true,
                ),
                TrackerAccount(
                    syncId = TrackerIds.KITSU,
                    name = "Kitsu",
                    loginKind = TrackerLoginKind.CREDENTIALS,
                    isLogged = false,
                    isEmailLogin = true,
                ),
                TrackerAccount(
                    syncId = TrackerIds.MANGA_UPDATES,
                    name = "MangaUpdates",
                    loginKind = TrackerLoginKind.CREDENTIALS,
                    isLogged = false,
                    isBusy = true,
                ),
            ),
        enhanced =
            listOf(
                TrackerAccount(
                    syncId = TrackerIds.KOMGA,
                    name = "Komga",
                    loginKind = TrackerLoginKind.ENHANCED,
                    isLogged = true,
                ),
            ),
    )

/**
 * The sheet's content on a sheet-colored surface, with its dialogs, as the modal sheet shows them. Covers are drawn
 * from a painted bitmap, so tests never reach the network.
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun SheetSample(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions = TrackingSheetActions(),
    darkTheme: Boolean = false,
) {
    val cover = paintedCover().asImage()

    CompositionLocalProvider(
        LocalInspectionMode provides true,
        LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
    ) {
        TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.padding(top = scaled(16.dp))) {
                    TrackingSheetContent(state = state, actions = actions)
                }
            }

            TrackingSheetDialog(state = state, onEvent = actions.onEvent)
        }
    }
}

private fun paintedCover(): Bitmap {
    val bitmap = Bitmap.createBitmap(COVER_WIDTH, COVER_HEIGHT, Bitmap.Config.ARGB_8888)

    Canvas(bitmap).drawColor(COVER_COLOR)

    return bitmap
}

private const val COVER_WIDTH = 56
private const val COVER_HEIGHT = 80
private const val COVER_COLOR = 0xFF1E5AA8.toInt()

@Composable
internal fun TrackersSample(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit = {},
    darkTheme: Boolean = false,
) {
    TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
        TrackersContent(state = state, onEvent = onEvent, onBack = {})
    }
}
