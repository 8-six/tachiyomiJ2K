package eu.kanade.tachiyomi.feature.manga.screens

import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.ChapterDownloadButton
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiSwap
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.domain.chapter.namesNumber
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.ChapterNaming
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow

// Material's disabled strength, as J2K's hint color: a read chapter is told apart at a glance.
private const val READ_ALPHA = 0.38f

// On the selected row's color the disabled strength is too faint to read.
private const val SELECTED_READ_ALPHA = 0.6f

/** A chapter row, with [ChapterTextGap] over and under its two lines. */
internal val ChapterRowHeight = 56.dp
internal val ChapterTextGap = 10.dp

/**
 * One chapter row, J2K's card: the title over the date and scanlator, and a round download button. While
 * [isSelecting], a tap picks or unpicks the row and the button gives way to a checkbox; a long press starts the
 * selection or extends it to this row, and one picked chapter offers its menu in the selection bar.
 */
@Suppress("LongParameterList", "LongMethod") // The row, how it shows and its three gestures.
@Composable
internal fun ChapterItem(
    chapter: EntryChapterRow,
    kind: MediaKind,
    isTitleHidden: Boolean,
    isSelecting: Boolean,
    isSelected: Boolean,
    isDownloadable: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEvent: (EntryChapterEvent) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val alpha =
        when {
            !chapter.isRead && !chapter.isHidden -> 1f
            isSelected -> SELECTED_READ_ALPHA
            else -> READ_ALPHA
        }

    val title = chapterTitle(chapter, isTitleHidden)
    val hiddenLabel = stringResource(R.string.entry_chapter_hidden).takeIf { chapter.isHidden }
    val details = listOfNotNull(hiddenLabel) + chapterDetails(chapter, kind)
    val container by animateColorAsState(
        targetValue = if (isSelected) scheme.secondaryContainer else tachiCardColor(),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "row",
    )

    val selectLabel = stringResource(R.string.entry_select)
    val select = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onLongClick()
    }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.scaled(ChapterRowHeight))
                .background(container)
                .semantics { if (isSelecting) selected = isSelected }
                .combinedClickable(onClick = onClick, onLongClick = select, onLongClickLabel = selectLabel)
                .padding(start = LocalTachiSpacing.current.scaled(16.dp), end = LocalTachiSpacing.current.scaled(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chapter.isBookmarked) {
            Box(modifier = Modifier.padding(end = LocalTachiSpacing.current.scaled(12.dp))) {
                BookmarkIcon(color = chapter.bookmarkColor)
            }
        }

        Column(modifier = Modifier.weight(1f).padding(vertical = LocalTachiSpacing.current.scaled(ChapterTextGap))) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface.copy(alpha = alpha),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(separator = " • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        RowEnd(
            chapter = chapter,
            isSelecting = isSelecting,
            isSelected = isSelected,
            isDownloadable = isDownloadable,
            onEvent = onEvent,
        )
    }
}

// One slot for the checkbox and the download button, so the title keeps its width and the two share their center.
@Composable
private fun RowEnd(
    chapter: EntryChapterRow,
    isSelecting: Boolean,
    isSelected: Boolean,
    isDownloadable: Boolean,
    onEvent: (EntryChapterEvent) -> Unit,
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(LocalTachiSpacing.current.control)) {
        TachiSwap(target = isSelecting) { isPicking ->
            // The checkbox only shows the pick; the whole row takes the tap.
            if (isPicking) {
                TachiCheckbox(checked = isSelected)
            } else if (isDownloadable) {
                // A local chapter is already a file on the device, so J2K shows no download button.
                ChapterDownloadButton(
                    download = chapter.download ?: ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED),
                    onAction = { action ->
                        onEvent(EntryChapterEvent.DownloadRequested(path = chapter.path, action = action))
                    },
                )
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun progress(
    chapter: EntryChapterRow,
    kind: MediaKind,
): String? =
    when {
        chapter.isRead -> stringResource(R.string.entry_chapter_read)
        chapter.position == 0L -> null
        kind == MediaKind.MANGA -> stringResource(R.string.entry_chapter_page, chapter.position + 1)
        else -> stringResource(R.string.entry_chapter_started)
    }

@Composable
internal fun BookmarkIcon(color: Int) {
    Icon(
        painter = painterResource(R.drawable.ic_bookmark_24dp),
        contentDescription = stringResource(R.string.entry_bookmarked),
        tint = if (color == 0) MaterialTheme.colorScheme.primary else Color(color),
    )
}

/** When the chapter came out, how far it was read and who translated it: what is known of them. */
@Composable
@ReadOnlyComposable
internal fun chapterDetails(
    chapter: EntryChapterRow,
    kind: MediaKind,
): List<String> = listOfNotNull(uploadedLabel(chapter), progress(chapter, kind), chapter.scanlator?.ifBlank { null })

private fun uploadedLabel(chapter: EntryChapterRow): String? =
    chapter.uploadDate ?: chapter.uploadedAt.takeIf { millis -> millis > 0 }?.let { millis ->
        DateUtils.getRelativeTimeSpanString(millis).toString()
    }

@Composable
@ReadOnlyComposable
internal fun chapterTitle(
    chapter: EntryChapterRow,
    isTitleHidden: Boolean,
): String {
    val number = chapter.number ?: return chapter.title
    val label = stringResource(R.string.entry_chapter_number, number)

    return when {
        isTitleHidden || chapter.naming == ChapterNaming.NUMBER_ONLY -> {
            label
        }

        chapter.naming == ChapterNaming.NUMBER_AND_TITLE && !chapter.title.namesNumber(number) -> {
            stringResource(R.string.entry_chapter_number_title, number, chapter.title)
        }

        else -> {
            chapter.title
        }
    }
}
