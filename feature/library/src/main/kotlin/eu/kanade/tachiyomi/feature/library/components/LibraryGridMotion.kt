package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.IntOffset
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.sectionId
import kotlinx.coroutines.delay

private const val FOLD_MILLIS = 500L

/** The motion of the grid's items while it goes through [change]. */
@Immutable
internal data class LibraryGridMotion(
    private val change: LibraryGridChange,
    private val scheme: MotionScheme,
    /** Always set but with reduced motion: a cover that leaves keeps the spec it had before the change. */
    val coverFadeOut: FiniteAnimationSpec<Float>?,
) {
    val fadeIn: FiniteAnimationSpec<Float>?
        get() = if (change == LibraryGridChange.JUMP) null else scheme.defaultEffectsSpec()

    /** A fold moves all below it as one, without the bounce that would open gaps. */
    val placement: FiniteAnimationSpec<IntOffset>?
        get() =
            when (change) {
                LibraryGridChange.JUMP -> null
                LibraryGridChange.FOLD -> scheme.defaultEffectsSpec()
                LibraryGridChange.NONE -> scheme.defaultSpatialSpec()
            }

    /** The entries around a drag make room for it fast. */
    val givingWay: FiniteAnimationSpec<IntOffset>?
        get() = if (change == LibraryGridChange.NONE) scheme.fastSpatialSpec() else placement
}

/** How the grid moves now: a change counts from the composition that makes it until the grid has shown it. */
@Suppress("UnstableCollections") // The sections come from the grid's model and change with it.
@Composable
internal fun rememberLibraryGridMotion(
    gridSize: Float,
    sections: List<LibrarySection>,
    isReduced: Boolean,
): LibraryGridMotion {
    val folds = sections.map { section -> section.isCollapsed }
    val items = gridSize to sections.map { section -> section.sectionId() to section.entries.size }
    val last = remember { LibraryGridArrangement(items = items, folds = folds) }
    val scheme = MaterialTheme.motionScheme
    val foldFade = remember(scheme) { LibraryFoldFade(fade = scheme.fastEffectsSpec(), arrangement = last) }
    var change by
        remember(items, folds) {
            mutableStateOf(last.changeTo(items = items, folds = folds, isReduced = isReduced))
        }

    LaunchedEffect(items, folds) {
        // The items drop a slide whose spec goes away, so a fold stays until it ends.
        if (change == LibraryGridChange.FOLD) delay(FOLD_MILLIS)

        withFrameNanos { }
        withFrameNanos { }
        change = LibraryGridChange.NONE
    }

    return LibraryGridMotion(change = change, scheme = scheme, coverFadeOut = foldFade.takeUnless { isReduced })
}
