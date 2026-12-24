package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.manga.state.TransitionSide

const val MANGA_READER_TRANSITION_TAG = "manga_reader_transition"

private val TransitionMaxWidth = 480.dp

/**
 * J2K's page between two chapters: the chapter being left, the one ahead, and a warning when chapters are missing
 * between them. The button replaces J2K's swipe into the adjacent chapter, which this reader loads one at a time.
 */
@Composable
internal fun ChapterTransitionPage(
    transition: ChapterTransition,
    onOpenChapter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val isNext = transition.side == TransitionSide.NEXT
    val target = transition.toTitle

    Column(
        modifier =
            modifier
                .testTag(MANGA_READER_TRANSITION_TAG)
                .sizeIn(maxWidth = TransitionMaxWidth)
                .padding(spacing.large),
        verticalArrangement = Arrangement.spacedBy(spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (target == null) {
            Text(
                text = stringResource(transition.side.emptyText()),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        } else {
            val first = if (isNext) transition.fromTitle else target
            val second = if (isNext) target else transition.fromTitle
            // J2K marks the chapter ahead: the upper one going back, the lower one going on.
            val isMarked = transition.isTargetDownloaded

            TransitionChapter(
                label = stringResource(transition.side.firstLabel()),
                title = first,
                isDownloaded = isMarked.takeUnless { isNext },
            )
            TransitionChapter(
                label = stringResource(transition.side.secondLabel()),
                title = second,
                isDownloaded = isMarked.takeIf { isNext },
            )

            if (transition.missingChapters > 0) MissingChaptersWarning(count = transition.missingChapters)

            TachiTonalButton(
                onClick = onOpenChapter,
                modifier = Modifier.sizeIn(minHeight = TachiTokens.TouchTarget),
            ) {
                Icon(
                    painter = painterResource(transition.side.buttonIcon()),
                    contentDescription = null,
                    modifier = Modifier.size(TachiTokens.Icon),
                )
                Spacer(modifier = Modifier.width(spacing.small))
                Text(text = stringResource(transition.side.buttonText()))
            }
        }
    }
}

@StringRes
private fun TransitionSide.emptyText(): Int =
    when (this) {
        TransitionSide.PREVIOUS -> R.string.manga_reader_no_previous_chapter
        TransitionSide.NEXT -> R.string.manga_reader_no_next_chapter
    }

@StringRes
private fun TransitionSide.firstLabel(): Int =
    when (this) {
        TransitionSide.PREVIOUS -> R.string.manga_reader_transition_previous
        TransitionSide.NEXT -> R.string.manga_reader_transition_finished
    }

@StringRes
private fun TransitionSide.secondLabel(): Int =
    when (this) {
        TransitionSide.PREVIOUS -> R.string.manga_reader_transition_current
        TransitionSide.NEXT -> R.string.manga_reader_transition_next
    }

@StringRes
private fun TransitionSide.buttonText(): Int =
    when (this) {
        TransitionSide.PREVIOUS -> R.string.manga_reader_previous_chapter
        TransitionSide.NEXT -> R.string.manga_reader_next_chapter
    }

@DrawableRes
private fun TransitionSide.buttonIcon(): Int =
    when (this) {
        TransitionSide.PREVIOUS -> R.drawable.ic_skip_previous_24dp
        TransitionSide.NEXT -> R.drawable.ic_skip_next_24dp
    }

@Composable
private fun TransitionChapter(
    label: String,
    title: String,
    isDownloaded: Boolean?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )

            if (isDownloaded != null) DownloadMark(isDownloaded = isDownloaded)
        }
    }
}

@Composable
private fun DownloadMark(
    isDownloaded: Boolean,
    modifier: Modifier = Modifier,
) {
    val icon = if (isDownloaded) R.drawable.ic_file_download_24dp else R.drawable.ic_cloud_24dp
    val label = if (isDownloaded) R.string.manga_reader_downloaded else R.string.manga_reader_not_downloaded

    Icon(
        painter = painterResource(icon),
        contentDescription = stringResource(label),
        modifier = modifier.size(TachiTokens.Icon),
    )
}

@Composable
private fun MissingChaptersWarning(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                modifier = Modifier.size(TachiTokens.Icon),
            )
            Text(
                text = pluralStringResource(R.plurals.manga_reader_missing_chapters, count, count),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Preview
@Composable
private fun ChapterTransitionPagePreview() {
    TachiTheme(dynamicColor = false) {
        Surface {
            ChapterTransitionPage(
                transition =
                    ChapterTransition(
                        side = TransitionSide.NEXT,
                        fromTitle = "Chapter 3",
                        toTitle = "Chapter 6",
                        missingChapters = 2,
                    ),
                onOpenChapter = {},
            )
        }
    }
}
