package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.snap

/**
 * Fades the covers of a category that folds. Any other cover leaves at once, or it would lie under what takes its
 * place. It is asked as the fade starts, since a cover that left no longer recomposes.
 */
internal class LibraryFoldFade(
    private val fade: FiniteAnimationSpec<Float>,
    private val arrangement: LibraryGridArrangement,
) : FiniteAnimationSpec<Float> {
    override fun <V : AnimationVector> vectorize(
        converter: TwoWayConverter<Float, V>,
    ): VectorizedFiniteAnimationSpec<V> = (if (arrangement.isFolding) fade else snap()).vectorize(converter)
}
