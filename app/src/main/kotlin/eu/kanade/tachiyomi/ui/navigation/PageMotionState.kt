package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import eu.kanade.tachiyomi.ui.main.MainDestination

// The pages animate themselves in the entry decorator; the display keeps the one that leaves until its
// own animation on the entry's transition ends.
private val PageTransform: ContentTransform = EnterTransition.None togetherWith ExitTransition.None

/**
 * The kind of the motion that runs, shared by the display's transition specs, which set it, and the pages,
 * which draw it. Plain fields: the specs run in composition just before the pages read them.
 */
internal class PageMotionState {
    var kind = PageMotionKind.PUSH
    private var destination: MainDestination? = null
    private var previous: MainDestination? = null

    /** Records the screen on show, so a spec can tell a Recents mode swap from a tab change. */
    fun onDestination(current: MainDestination?) {
        if (current != destination) {
            previous = destination
            destination = current
        }
    }

    fun onPush(isRoot: Boolean): ContentTransform {
        kind =
            when {
                !isRoot -> PageMotionKind.PUSH
                previous?.isRecents == true && destination?.isRecents == true -> PageMotionKind.SWAP
                else -> PageMotionKind.TAB
            }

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

    /** A page at rest ends the gesture, so a later back button moves as a pop. */
    fun onSettled() {
        if (kind == PageMotionKind.PREDICTIVE) kind = PageMotionKind.POP
    }
}
