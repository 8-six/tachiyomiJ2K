package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/** A bar of either reader slides in from the [edge] it rests on. */
@Composable
@ReadOnlyComposable
fun readerBarEnter(edge: ReaderBarEdge): EnterTransition {
    val motion = MaterialTheme.motionScheme

    return slideInVertically(motion.defaultSpatialSpec()) { height -> edge.direction * height } +
        fadeIn(motion.defaultEffectsSpec())
}

/** A bar of either reader slides out past its [edge]. */
@Composable
@ReadOnlyComposable
fun readerBarExit(edge: ReaderBarEdge): ExitTransition {
    val motion = MaterialTheme.motionScheme

    return slideOutVertically(motion.defaultSpatialSpec()) { height -> edge.direction * height } +
        fadeOut(motion.defaultEffectsSpec())
}
