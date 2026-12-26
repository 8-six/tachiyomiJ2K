package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
        private set

    /** How far the back gesture has gone, kept by the pages as they are drawn. */
    var dragged = 0f

    /** How far it had gone when the finger let go of it, or null while it lasts. */
    var releasedAt: Float? = null
        private set

    fun onPush(isRoot: Boolean): ContentTransform {
        kind = if (isRoot) PageMotionKind.TAB else PageMotionKind.PUSH

        return PageTransform
    }

    // The gesture's commit comes through here too: the pages go on from where the finger left them.
    fun onPop(): ContentTransform {
        if (kind != PageMotionKind.PREDICTIVE) {
            kind = PageMotionKind.POP
        } else if (releasedAt == null) {
            releasedAt = dragged
        }

        return PageTransform
    }

    fun onPredictivePop(): ContentTransform {
        if (kind != PageMotionKind.PREDICTIVE) dragged = 0f

        kind = PageMotionKind.PREDICTIVE
        releasedAt = null

        return PageTransform
    }

    /** A page at rest ends the gesture, so a later back button moves as a pop. */
    fun onSettled() {
        if (kind == PageMotionKind.PREDICTIVE) kind = PageMotionKind.POP

        releasedAt = null
    }
}
