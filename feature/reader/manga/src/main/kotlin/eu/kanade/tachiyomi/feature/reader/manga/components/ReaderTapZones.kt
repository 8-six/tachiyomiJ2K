package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.TapNavigation
import eu.kanade.tachiyomi.feature.reader.manga.state.TapRegion
import eu.kanade.tachiyomi.feature.reader.manga.state.TapZone
import eu.kanade.tachiyomi.feature.reader.manga.state.inverted

const val MANGA_READER_TAP_ZONES_TAG = "manga_reader_tap_zones"
private const val ZONE_ALPHA = 0.8f

// A zone beside the vertical bar is narrower than its name at full size.
private val LabelMinSize = 12.sp

/**
 * J2K's navigation overlay: each tap zone tinted and named. It takes no touches. The names keep clear of what stands
 * at the screen's sides, [beside].
 */
@Composable
internal fun ReaderTapZones(
    state: MangaReaderUiState,
    beside: PaddingValues.Absolute = PaddingValues.Absolute(),
) {
    AnimatedVisibility(
        visible = state.isTapZonesShown && state.error == null && !state.isLoading,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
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
                    room = beside.within(shown),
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

// The part of this room that falls in a zone at the screen's side.
@Composable
@ReadOnlyComposable
private fun PaddingValues.Absolute.within(zone: TapZone): PaddingValues {
    val direction = LocalLayoutDirection.current

    return PaddingValues.Absolute(
        left = if (zone.left <= 0f) calculateLeftPadding(direction) else 0.dp,
        right = if (zone.right >= 1f) calculateRightPadding(direction) else 0.dp,
    )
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
    room: PaddingValues,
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
        Text(
            text = stringResource(label),
            modifier = Modifier.padding(room),
            color = content,
            maxLines = 1,
            softWrap = false,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = LabelMinSize,
                    maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                ),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}
