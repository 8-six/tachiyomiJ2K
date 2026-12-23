package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.TapNavigation
import eu.kanade.tachiyomi.feature.reader.manga.state.TapRegion
import eu.kanade.tachiyomi.feature.reader.manga.state.inverted

const val MANGA_READER_TAP_ZONES_TAG = "manga_reader_tap_zones"
private const val ZONE_ALPHA = 0.8f

/** J2K's navigation overlay: each tap zone tinted and named. It takes no touches. */
@Composable
internal fun ReaderTapZones(state: MangaReaderUiState) {
    AnimatedVisibility(
        visible = state.isTapZonesShown && state.error == null && !state.isLoading,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val mode = state.readingMode
        val settings = state.settings
        val navigation =
            TapNavigation.forMode(
                navigationMode = if (mode.isPaged) settings.pagerNavigation else settings.webtoonNavigation,
                readingMode = mode,
            )
        val invert = if (mode.isPaged) settings.pagerInvert else settings.webtoonInvert
        val isRightToLeft = mode == ReadingMode.RIGHT_TO_LEFT

        BoxWithConstraints(modifier = Modifier.fillMaxSize().testTag(MANGA_READER_TAP_ZONES_TAG)) {
            navigation.zones.forEach { zone ->
                val shown = zone.inverted(invert)

                ZoneLabel(
                    region = shown.region.directional(isRightToLeft),
                    // A tap is read by where it lands on the screen, so no layout direction mirrors the zones.
                    modifier =
                        Modifier
                            .align(AbsoluteAlignment.TopLeft)
                            .absoluteOffset(x = maxWidth * shown.left, y = maxHeight * shown.top)
                            .size(
                                width = maxWidth * (shown.right - shown.left),
                                height = maxHeight * (shown.bottom - shown.top),
                            ),
                )
            }
        }
    }
}

// J2K names a left or right zone after where it leads in the reading direction.
private fun TapRegion.directional(isRightToLeft: Boolean): TapRegion =
    when (this) {
        TapRegion.LEFT -> if (isRightToLeft) TapRegion.NEXT else TapRegion.PREVIOUS
        TapRegion.RIGHT -> if (isRightToLeft) TapRegion.PREVIOUS else TapRegion.NEXT
        TapRegion.MENU, TapRegion.PREVIOUS, TapRegion.NEXT -> this
    }

@Composable
private fun ZoneLabel(
    region: TapRegion,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val (container: Color, content: Color) =
        if (region == TapRegion.PREVIOUS) {
            colors.errorContainer to colors.onErrorContainer
        } else {
            colors.primaryContainer to colors.onPrimaryContainer
        }

    val isPrevious = region == TapRegion.PREVIOUS
    val label = if (isPrevious) R.string.manga_reader_zone_previous else R.string.manga_reader_zone_next

    Box(modifier = modifier.background(container.copy(alpha = ZONE_ALPHA)), contentAlignment = Alignment.Center) {
        Text(stringResource(label), color = content, style = MaterialTheme.typography.titleLarge)
    }
}
