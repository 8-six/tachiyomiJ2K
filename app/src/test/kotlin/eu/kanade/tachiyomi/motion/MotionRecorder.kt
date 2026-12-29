package eu.kanade.tachiyomi.motion

import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

/** The cover or the row of [work], which some lists describe to a screen reader in one sentence. */
internal fun hasTitle(work: ExampleWork): SemanticsMatcher =
    hasText(work.title) or hasContentDescription(work.title, substring = true)

/**
 * Plays a script on the running app and writes one image per [FRAME_MILLIS] into [folder].
 *
 * The animation clock moves by one frame at a time, however long the capture takes, so the images show each animation
 * at its own speed. `frames.csv` holds the step and the finger of every image, for `tools/motion/gif.py` to draw.
 */
internal class MotionRecorder(
    private val rule: ComposeTestRule,
    private val folder: File,
) {
    private val frames = StringBuilder()
    private var count = 0
    private var clock = 0L
    private var finger: Offset? = null
    private var step = ""

    fun record(script: MotionRecorder.() -> Unit) {
        folder.deleteRecursively()
        folder.mkdirs()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        clock = rule.mainClock.currentTime

        try {
            script()
        } finally {
            File(folder, "frames.csv").writeText(frames.toString())
        }
    }

    /** Names what happens from here on. */
    fun step(name: String) {
        step = name
    }

    fun hold(millis: Int) {
        repeat(millis / FRAME_MILLIS) { frame() }
    }

    fun tap(
        target: SemanticsMatcher,
        inside: String? = null,
        then: Int = SETTLE_MILLIS,
    ) {
        press(target = target, inside = inside, millis = TAP_MILLIS)
        hold(then)
    }

    /** Taps the page at [at], as a part of its size. */
    fun tap(at: Offset) {
        drag(from = at, by = Offset.Zero, millis = TAP_MILLIS)
    }

    fun longPress(
        target: SemanticsMatcher,
        inside: String? = null,
        then: Int = SETTLE_MILLIS,
    ) {
        press(target = target, inside = inside, millis = LONG_PRESS_MILLIS)
        hold(then)
    }

    /** Drags the middle of the page up or down by [by], from [from], both as a part of its height. */
    fun scroll(
        from: Float,
        by: Float,
        millis: Int = DRAG_MILLIS,
        then: Int = SETTLE_MILLIS,
    ) {
        drag(from = Offset(x = 0.5f, y = from), by = Offset(x = 0f, y = by), millis = millis, then = then)
    }

    /** Moves the finger over the page by [by], as a part of the size of the page. */
    fun drag(
        from: Offset,
        by: Offset,
        millis: Int = DRAG_MILLIS,
        then: Int = SETTLE_MILLIS,
    ) {
        val size = page().fetchSemanticsNode().size
        val start = Offset(x = size.width * from.x, y = size.height * from.y)

        move(from = start, to = start + Offset(x = size.width * by.x, y = size.height * by.y), millis = millis)
        hold(then)
    }

    /** Moves the finger sideways over [target], by a part of the width of the page. */
    fun swipe(
        target: SemanticsMatcher,
        by: Float,
        inside: String? = null,
        then: Int = SWIPE_SETTLE_MILLIS,
    ) {
        val width = page().fetchSemanticsNode().size.width
        val row = find(target, inside).fetchSemanticsNode()
        val start = Offset(x = width * if (by > 0) 0.25f else 0.75f, y = row.boundsInRoot.center.y)

        move(from = start, to = start + Offset(x = width * by, y = 0f), millis = DRAG_MILLIS)
        hold(then)
    }

    fun type(
        target: SemanticsMatcher,
        text: String,
        then: Int = SETTLE_MILLIS,
    ) {
        for (letter in text) {
            find(target).performTextInput(letter.toString())
            hold(TYPE_MILLIS)
        }

        hold(then)
    }

    /** The keyboard's own key on [target], which runs a search. */
    fun submit(
        target: SemanticsMatcher,
        then: Int = SETTLE_MILLIS,
    ) {
        find(target).performImeAction()
        hold(then)
    }

    /** The system's back, given to the window on top. */
    fun back(then: Int = SETTLE_MILLIS) {
        val window = page().fetchSemanticsNode().window()

        window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
        hold(then)
    }

    /** Records until [target] is there, for what the app loads on another thread. */
    fun waitFor(
        target: SemanticsMatcher,
        inside: String? = null,
    ) {
        var waited = 0

        while (nodes(target, inside).fetchSemanticsNodes().isEmpty()) {
            check(waited < WAIT_MILLIS) {
                "nothing matched ${target.description} during \"$step\", which shows ${shown()}"
            }

            frame()
            waited += FRAME_MILLIS
        }
    }

    private fun press(
        target: SemanticsMatcher,
        inside: String?,
        millis: Int,
    ) {
        waitFor(target, inside)

        val node = find(target, inside)

        check(node.isDisplayed()) { "${target.description} is off the screen during \"$step\"" }
        check(node.fetchSemanticsNode().window() === page().fetchSemanticsNode().window()) {
            "${target.description} is under another window during \"$step\""
        }

        val pressed = node.fetchSemanticsNode()

        finger = pressed.positionOnScreen + Offset(x = pressed.size.width / 2f, y = pressed.size.height / 2f)
        node.performTouchInput { down(center) }
        hold(millis)
        node.performTouchInput { up() }
        finger = null
    }

    private fun move(
        from: Offset,
        to: Offset,
        millis: Int,
    ) {
        val page = page()
        val moves = millis / FRAME_MILLIS

        page.performTouchInput { down(from) }

        for (index in 1..moves) {
            val position = from + (to - from) * (index.toFloat() / moves)

            finger = position
            page.performTouchInput { moveTo(position, delayMillis = FRAME_MILLIS.toLong()) }
            frame()
        }

        page.performTouchInput { up() }
        finger = null
    }

    private fun shown(): List<String> =
        rule
            .onAllNodes(hasText("", substring = true) or hasContentDescription("", substring = true))
            .fetchSemanticsNodes()
            .takeLast(SHOWN_NODES)
            .map { node ->
                val texts = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }

                (texts + node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() })
                    .joinToString("|")
            }

    // The window on top: a sheet or a dialog when one is open. A label that floats over the page takes no touch.
    private fun page(): SemanticsNodeInteraction {
        val windows = rule.onAllNodes(isRoot())

        return windows[windows.fetchSemanticsNodes().indexOfLast { node -> node.window().takesFocus() }]
    }

    private fun SemanticsNode.window(): View = (checkNotNull(root) as ViewRootForTest).view.rootView

    private fun View.takesFocus(): Boolean {
        val flags = (layoutParams as WindowManager.LayoutParams).flags

        return flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE == 0
    }

    // The last one, because a page under the one shown stays composed.
    private fun find(
        target: SemanticsMatcher,
        inside: String? = null,
    ): SemanticsNodeInteraction {
        val found = nodes(target, inside)

        return found[if (inside == null) found.fetchSemanticsNodes().lastIndex else 0]
    }

    private fun nodes(
        target: SemanticsMatcher,
        inside: String?,
    ) = rule.onAllNodes(if (inside == null) target else target and hasAnyAncestor(hasTestTag(inside)))

    @OptIn(ExperimentalRoborazziApi::class)
    private fun frame() {
        clock += FRAME_MILLIS
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MILLIS.toLong()))
        // A touch moves the clock too, so only what is left of the frame is added.
        (clock - rule.mainClock.currentTime).takeIf { left -> left > 0 }?.let(rule.mainClock::advanceTimeBy)
        captureScreenRoboImage(
            file = File(folder, "${count.toString().padStart(length = 4, padChar = '0')}.png"),
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
        frames.append("$count;${finger?.x ?: ""};${finger?.y ?: ""};$step\n")
        count++
    }

    private companion object {
        const val FRAME_MILLIS = 32
        const val TAP_MILLIS = 96
        const val LONG_PRESS_MILLIS = 640
        const val DRAG_MILLIS = 288
        const val TYPE_MILLIS = 128
        const val SETTLE_MILLIS = 640
        const val SWIPE_SETTLE_MILLIS = 900
        const val WAIT_MILLIS = 4_000
        const val SHOWN_NODES = 40
    }
}
