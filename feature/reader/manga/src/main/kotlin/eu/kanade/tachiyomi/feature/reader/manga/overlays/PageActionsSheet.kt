package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.LongPressedPages
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.PageAction
import eu.kanade.tachiyomi.core.ui.R as UiR

const val MANGA_READER_PAGE_ACTIONS_TAG = "manga_reader_page_actions"

/** J2K's page long-press sheet: share, save or set as cover, per page of a spread and for the spread as one image. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageActionsSheet(
    pages: LongPressedPages,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiModalBottomSheet(
        onDismissRequest = { onEvent(MangaReaderEvent.PageActionsDismissed) },
        modifier = modifier,
    ) {
        PageActionsSheetContent(pages = pages, onEvent = onEvent, modifier = Modifier.navigationBarsPadding())
    }
}

@Composable
internal fun PageActionsSheetContent(
    pages: LongPressedPages,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.manga_reader_page_actions)

    Column(
        modifier =
            modifier
                .testTag(MANGA_READER_PAGE_ACTIONS_TAG)
                .semantics { paneTitle = title }
                .verticalScroll(rememberScrollState())
                .padding(bottom = LocalTachiSpacing.current.medium),
    ) {
        pages.actions.forEach { action ->
            TachiListItem(
                modifier =
                    Modifier.clickable(role = Role.Button) {
                        onEvent(MangaReaderEvent.PageActionChosen(action))
                    },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                leadingContent = { Icon(painter = painterResource(action.iconRes()), contentDescription = null) },
            ) {
                Text(text = stringResource(action.labelRes()))
            }
        }
    }
}

@StringRes
private fun PageAction.labelRes(): Int =
    when (this) {
        PageAction.SHARE -> UiR.string.ui_share
        PageAction.SAVE -> UiR.string.ui_save
        PageAction.SET_COVER -> R.string.manga_reader_set_as_cover
        PageAction.SHARE_SECOND -> R.string.manga_reader_share_second_page
        PageAction.SAVE_SECOND -> R.string.manga_reader_save_second_page
        PageAction.SET_SECOND_AS_COVER -> R.string.manga_reader_set_second_page_as_cover
        PageAction.SHARE_FIRST -> R.string.manga_reader_share_first_page
        PageAction.SAVE_FIRST -> R.string.manga_reader_save_first_page
        PageAction.SET_FIRST_AS_COVER -> R.string.manga_reader_set_first_page_as_cover
        PageAction.SHARE_COMBINED -> R.string.manga_reader_share_combined_pages
        PageAction.SAVE_COMBINED -> R.string.manga_reader_save_combined_pages
    }

// J2K draws the second page's actions with outlined icons, so the two pages' rows read apart.
@DrawableRes
private fun PageAction.iconRes(): Int =
    when (this) {
        PageAction.SHARE, PageAction.SHARE_FIRST -> R.drawable.ic_share_24dp
        PageAction.SAVE, PageAction.SAVE_FIRST -> R.drawable.ic_save_24dp
        PageAction.SET_COVER, PageAction.SET_FIRST_AS_COVER -> R.drawable.ic_photo_24dp
        PageAction.SHARE_SECOND -> R.drawable.ic_outline_share_24dp
        PageAction.SAVE_SECOND -> R.drawable.ic_outline_save_24dp
        PageAction.SET_SECOND_AS_COVER -> R.drawable.ic_outline_photo_24dp
        PageAction.SHARE_COMBINED -> R.drawable.ic_share_all_outline_24dp
        PageAction.SAVE_COMBINED -> R.drawable.ic_save_all_outline_24dp
    }

@Preview
@Composable
private fun PageActionsSheetContentPreview() {
    TachiTheme(dynamicColor = false) {
        PageActionsSheetContent(pages = LongPressedPages(page = 2, second = 3), onEvent = {})
    }
}
