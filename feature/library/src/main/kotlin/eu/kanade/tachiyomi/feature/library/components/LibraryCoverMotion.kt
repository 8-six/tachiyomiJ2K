package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.TileCoverFlight
import eu.kanade.tachiyomi.core.ui.cover.tileCoverFlight
import eu.kanade.tachiyomi.core.ui.cover.tileSharedCover
import eu.kanade.tachiyomi.core.ui.cover.touchesSharedCover

// A tile without an origin, as in previews, has no cover to move.
@Composable
internal fun Modifier.touchesLibraryCover(
    key: WorkKey,
    origin: String?,
): Modifier = if (origin == null) this else touchesSharedCover(work = key, origin = origin)

@Composable
internal fun Modifier.movingLibraryCover(
    key: WorkKey,
    origin: String?,
    shape: Shape,
): Modifier = if (origin == null) this else tileSharedCover(work = key, origin = origin, shape = shape)

@Composable
internal fun libraryCoverFlight(
    key: WorkKey,
    origin: String?,
    shape: Shape,
): TileCoverFlight =
    if (origin == null) TileCoverFlight() else tileCoverFlight(work = key, origin = origin, shape = shape)
