package eu.kanade.tachiyomi.ui.reader.novel

import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import eu.kanade.tachiyomi.R

/** Exposes individual passages when the reader draws text directly to a canvas. */
internal abstract class NovelAccessibleTextView(
    context: Context,
) : View(context) {
    data class Passage(
        val text: String,
        val start: Int,
        val end: Int,
        val heading: Boolean,
        val hasLinks: Boolean,
        val bounds: () -> Rect,
    )

    var onPassageAction: ((Int, Int, Int) -> Unit)? = null
    private var passages = emptyList<Passage>()
    private var passageKey: Any? = null
    private var selection: IntRange? = null
    private var selectedId = ExploreByTouchHelper.INVALID_ID

    private val helper =
        object : ExploreByTouchHelper(this) {
            override fun getVirtualViewAt(
                x: Float,
                y: Float,
            ): Int = passages.indexOfFirst { it.bounds().contains(x.toInt(), y.toInt()) }.takeIf { it >= 0 } ?: INVALID_ID

            override fun getVisibleVirtualViews(ids: MutableList<Int>) {
                ids.addAll(passages.indices)
            }

            override fun onPopulateNodeForVirtualView(
                id: Int,
                node: AccessibilityNodeInfoCompat,
            ) {
                val passage = passages.getOrNull(id)
                node.setBoundsInParent(passage?.bounds() ?: Rect())
                node.text = passage?.text.orEmpty()
                if (passage == null) return
                node.className = "android.widget.TextView"
                node.isHeading = passage.heading
                if (selectedId == id) selection?.let { node.setTextSelection(it.first, it.last) }
                node.addAction(AccessibilityNodeInfoCompat.ACTION_SET_SELECTION)
                node.addAction(AccessibilityNodeInfoCompat.ACTION_COPY)
                node.addAction(
                    AccessibilityNodeInfoCompat.AccessibilityActionCompat(HIGHLIGHT, context.getString(R.string.novel_highlight_passage)),
                )
                node.addAction(
                    AccessibilityNodeInfoCompat.AccessibilityActionCompat(CONTROLS, context.getString(R.string.novel_reader_controls)),
                )
                if (passage.hasLinks) {
                    node.addAction(
                        AccessibilityNodeInfoCompat.AccessibilityActionCompat(LINKS, context.getString(R.string.novel_passage_links)),
                    )
                }
            }

            override fun onPerformActionForVirtualView(
                id: Int,
                action: Int,
                arguments: Bundle?,
            ): Boolean {
                val passage = passages.getOrNull(id) ?: return false
                if (action == AccessibilityNodeInfoCompat.ACTION_SET_SELECTION) {
                    val length = passage.end - passage.start
                    val start = arguments?.getInt(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SELECTION_START_INT, -1) ?: -1
                    val end = arguments?.getInt(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SELECTION_END_INT, -1) ?: -1
                    if (start !in 0..length || end !in 0..length) return false
                    selectedId = id
                    selection = minOf(start, end)..maxOf(start, end)
                    invalidateVirtualView(id)
                    return true
                }
                if (action !in actions) return false
                val selected = selection?.takeIf { id == selectedId && it.first != it.last && action != LINKS }
                val start = passage.start + (selected?.first ?: 0)
                val end = selected?.let { passage.start + it.last } ?: passage.end
                onPassageAction?.invoke(action, start, end)
                return true
            }
        }

    init {
        ViewCompat.setAccessibilityDelegate(this, helper)
    }

    fun bindPassages(
        key: Any,
        passages: List<Passage>,
    ) {
        if (key != passageKey) {
            val focus = helper.keyboardFocusedVirtualViewId
            if (focus != ExploreByTouchHelper.INVALID_ID) helper.clearKeyboardFocusForVirtualView(focus)
            passageKey = key
            selection = null
            selectedId = ExploreByTouchHelper.INVALID_ID
        }
        this.passages = passages
        helper.invalidateRoot()
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean = helper.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)

    override fun dispatchKeyEvent(event: KeyEvent): Boolean = helper.dispatchKeyEvent(event) || super.dispatchKeyEvent(event)

    companion object {
        val HIGHLIGHT = generateViewId()
        val LINKS = generateViewId()
        val CONTROLS = generateViewId()
        const val COPY = AccessibilityNodeInfoCompat.ACTION_COPY
        private val actions = setOf(HIGHLIGHT, LINKS, CONTROLS, COPY)
    }
}
