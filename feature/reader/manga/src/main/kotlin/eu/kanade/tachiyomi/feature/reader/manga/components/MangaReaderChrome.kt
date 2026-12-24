package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.currentPageLabel
import eu.kanade.tachiyomi.feature.reader.manga.state.sliderLayoutDirection

const val MANGA_READER_PAGE_NUMBER_TAG = "manga_reader_page_number"

private const val CHROME_ALPHA = 0.95f

/** J2K's reader toolbar: back, the work's title and the open chapter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MangaReaderTopBar(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        TopAppBar(
            title = {
                // As in J2K, the title opens the work's details.
                val label = stringResource(R.string.manga_reader_open_entry)
                val open =
                    Modifier.clickable(onClickLabel = label, role = Role.Button) {
                        onEvent(MangaReaderEvent.EntryClicked)
                    }

                Column(
                    modifier = open.heightIn(min = TachiTokens.TouchTarget),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.chapterTitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.manga_reader_back),
                    onClick = onBack,
                )
            },
            actions = { AutomationButton(state = state, onEvent = onEvent) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }
}

/**
 * J2K's bottom chrome: chapter buttons around the page seekbar, which runs right to left in the right to left pager,
 * and the configured shortcuts with the settings button. The seekbar row is left out while the vertical bar shows.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MangaReaderBottomBar(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    isPageSeekShown: Boolean = true,
    onOpenInWebView: (() -> Unit)? = null,
) {
    val spacing = LocalTachiSpacing.current
    val direction = state.sliderLayoutDirection

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            // The bar's room is kept while the system bars are hidden, so it does not move as they come and go.
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                    .padding(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            if (isPageSeekShown) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    PageSeekRow(state = state, onEvent = onEvent)
                }
            }

            ShortcutRow(state = state, onEvent = onEvent, onOpenInWebView = onOpenInWebView)
        }
    }
}

@Composable
private fun PageSeekRow(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val isReady = !state.isLoading && state.error == null

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChapterButton(
            painter = painterResource(R.drawable.ic_skip_previous_24dp),
            description = stringResource(R.string.manga_reader_previous_chapter),
            isEnabled = isReady && state.hasPreviousChapter,
            onClick = { onEvent(MangaReaderEvent.PreviousChapterRequested) },
        )
        Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = state.currentPageLabel.takeIf { state.pages.isNotEmpty() }.orEmpty())

                // A chapter that failed has no pages to move through; its room stays.
                if (state.error == null) {
                    PageSlider(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.weight(1f).height(TachiTokens.TouchTarget))
                }

                Text(
                    text =
                        state.pages.size
                            .takeIf { size -> size > 0 }
                            ?.toString()
                            .orEmpty(),
                )
            }
        }

        ChapterButton(
            painter = painterResource(R.drawable.ic_skip_next_24dp),
            description = stringResource(R.string.manga_reader_next_chapter),
            isEnabled = isReady && state.hasNextChapter,
            onClick = { onEvent(MangaReaderEvent.NextChapterRequested) },
        )
    }
}

@Composable
internal fun ChapterButton(
    painter: Painter,
    description: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTooltip(label = description, modifier = modifier) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
            enabled = isEnabled,
        ) {
            Icon(painter = painter, contentDescription = description)
        }
    }
}

/** J2K's page number at the bottom while the chrome is hidden. */
@Composable
internal fun PageNumberLabel(
    state: MangaReaderUiState,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(
        modifier = modifier.testTag(MANGA_READER_PAGE_NUMBER_TAG),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = CHROME_ALPHA),
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Text(
            text = stringResource(R.string.manga_reader_page_number, state.currentPageLabel, state.pages.size),
            modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.extraSmall),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
