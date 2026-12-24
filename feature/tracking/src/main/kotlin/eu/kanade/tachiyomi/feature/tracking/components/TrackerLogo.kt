package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TrackerLogoColors
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.feature.tracking.R

private val LogoPadding = 4.dp
private val ProgressScrim = Color.Black.copy(alpha = 0.5f)

/** J2K's tracker logo on its brand color, with J2K's progress over it while a call runs. */
@Composable
fun TrackerLogo(
    syncId: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    isBusy: Boolean = false,
) {
    val color = TrackerLogoColors.forTracker(syncId)
    // A full-bleed logo draws its own background, as J2K's do.
    val isFullBleed = color.alpha == 0f

    Box(
        modifier =
            modifier
                .size(size)
                .clip(MaterialTheme.shapes.medium)
                .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(logoRes(syncId)),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(if (isFullBleed) 0.dp else LogoPadding),
        )

        if (isBusy) {
            Box(
                modifier = Modifier.fillMaxSize().background(ProgressScrim),
                contentAlignment = Alignment.Center,
            ) {
                TachiLoadingIndicator(modifier = Modifier.size(size / 2), color = Color.White)
            }
        }
    }
}

@DrawableRes
private fun logoRes(syncId: Int): Int =
    when (syncId) {
        TrackerIds.MYANIMELIST -> R.drawable.ic_tracker_mal
        TrackerIds.ANILIST -> R.drawable.ic_tracker_anilist
        TrackerIds.KITSU -> R.drawable.ic_tracker_kitsu
        TrackerIds.SHIKIMORI -> R.drawable.ic_tracker_shikimori
        TrackerIds.BANGUMI -> R.drawable.ic_tracker_bangumi
        TrackerIds.KOMGA -> R.drawable.ic_tracker_komga
        TrackerIds.MANGA_UPDATES -> R.drawable.ic_tracker_manga_updates
        TrackerIds.KAVITA -> R.drawable.ic_tracker_kavita
        TrackerIds.SUWAYOMI -> R.drawable.ic_tracker_suwayomi
        TrackerIds.HIKKA -> R.drawable.ic_tracker_hikka
        TrackerIds.MANGABAKA -> R.drawable.ic_tracker_mangabaka
        else -> R.drawable.ic_tracker_comick
    }
