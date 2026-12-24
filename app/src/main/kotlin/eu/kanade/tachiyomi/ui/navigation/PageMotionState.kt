package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.togetherWith

// The pages animate themselves in the entry decorator; the display keeps the one that leaves until its
// own animation on the entry's transition ends.
private val PageTransform: ContentTransform = EnterTransition.None togetherWith ExitTransition.None

/**
 * The kind of the motion that runs, shared by the display's transition specs, which set it, and the pages,
 * which draw it. Plain fields: the specs run in composition just before the pages read them.
 */
internal class PageMotionState {
    var kind = PageMotionKind.PUSH

    fun onPush(isRoot: Boolean): ContentTransform {
        kind = if (isRoot) PageMotionKind.TAB else PageMotionKind.PUSH

        return PageTransform
    }

    // The gesture's commit comes through here too; keeping its kind avoids a jump mid motion.
    fun onPop(): ContentTransform {
        if (kind != PageMotionKind.PREDICTIVE) kind = PageMotionKind.POP

        return PageTransform
    }

    fun onPredictivePop(): ContentTransform {
        kind = PageMotionKind.PREDICTIVE

        return PageTransform
    }

    /** For what moves with the page: the page's own time while a back gesture drags it, else null. */
    fun dragSpec(easing: Easing): FiniteAnimationSpec<Float>? =
        if (kind == PageMotionKind.PREDICTIVE) pageSpec(isInstant = false, easing = easing) else null

    /** A page at rest ends the gesture, so a later back button moves as a pop. */
    fun onSettled() {
        if (kind == PageMotionKind.PREDICTIVE) kind = PageMotionKind.POP
    }
}
