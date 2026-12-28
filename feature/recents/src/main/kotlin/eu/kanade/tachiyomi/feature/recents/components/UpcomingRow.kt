package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.feature.recents.state.UpcomingRelease

/** A predicted release: "Chapter 45 • Weekly" under the title. */
@Composable
internal fun UpcomingRow(
    release: UpcomingRelease,
    isOutlined: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RecentsWorkRow(
        title = release.work.title,
        line = release.chapterText() + PART_SEPARATOR + release.cadenceText(),
        cover = { RecentsWorkCover(work = release.work, isOutlined = isOutlined) },
        modifier = modifier.clickable(onClick = onClick),
    )
}
