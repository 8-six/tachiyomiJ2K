package eu.kanade.tachiyomi.ui.reader.novel

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.databinding.NovelReaderContentsSheetBinding
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog

// 8SIX -->

/**
 * The novel reader's contents panel: the series' chapters in reading order. The chapter being read is
 * highlighted and the list opens scrolled to it; tapping a chapter closes the sheet and opens that chapter.
 */
class NovelContentsSheet(
    activity: Activity,
    private val chapters: List<Chapter>,
    private val currentChapterId: Long?,
    private val onChapterClick: (Chapter) -> Unit,
) : E2EBottomSheetDialog<NovelReaderContentsSheetBinding>(activity) {
    override fun createBinding(inflater: LayoutInflater) = NovelReaderContentsSheetBinding.inflate(inflater)

    init {
        ViewCompat.setAccessibilityPaneTitle(binding.root, context.getString(R.string.view_chapters))
        recyclerView = binding.list
        binding.list.adapter = ChaptersAdapter()

        // Room for the navigation bar under the last row, plus a little breathing space
        val navigationBar =
            ViewCompat
                .getRootWindowInsets(activity.window.decorView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        binding.list.updatePadding(bottom = binding.list.paddingBottom + navigationBar + 8.dpToPx)

        sheetBehavior.peekHeight = context.resources.displayMetrics.heightPixels * 60 / 100
        sheetBehavior.skipCollapsed = false

        val currentIndex =
            currentChapterId?.let { id -> chapters.indexOfFirst { it.id == id } } ?: -1
        if (currentIndex >= 0) {
            binding.list.post {
                (binding.list.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(
                    currentIndex,
                    sheetBehavior.peekHeight / 3,
                )
            }
        }
    }

    private inner class ChaptersAdapter : RecyclerView.Adapter<ChapterViewHolder>() {
        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): ChapterViewHolder {
            val rowContext = parent.context
            val typedValue = TypedValue()
            val selectableBackground =
                if (
                    rowContext.theme.resolveAttribute(
                        android.R.attr.selectableItemBackground,
                        typedValue,
                        true,
                    ) &&
                    typedValue.resourceId != 0
                ) {
                    rowContext.getDrawable(typedValue.resourceId)
                } else {
                    null
                }
            val row =
                TextView(rowContext).apply {
                    layoutParams =
                        RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                    minHeight = 56.dpToPx
                    setPadding(24.dpToPx, 12.dpToPx, 24.dpToPx, 12.dpToPx)
                    gravity = Gravity.CENTER_VERTICAL
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    background = selectableBackground
                    isClickable = true
                }
            return ChapterViewHolder(row, selectableBackground)
        }

        override fun onBindViewHolder(
            holder: ChapterViewHolder,
            position: Int,
        ) {
            val chapter = chapters[position]
            val isCurrent = chapter.id != null && chapter.id == currentChapterId
            holder.textView.apply {
                text = chapter.name
                isSelected = isCurrent
                if (isCurrent) {
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(context.getResourceColor(R.attr.colorOnSecondaryContainer))
                    // An inset pill, as the active indicator of a navigation drawer, with a ripple on it
                    val pill =
                        GradientDrawable().apply {
                            cornerRadius = 28.dpToPx.toFloat()
                            setColor(context.getResourceColor(R.attr.colorSecondaryContainer))
                        }
                    val inset = InsetDrawable(pill, 12.dpToPx, 0, 12.dpToPx, 0)
                    background =
                        RippleDrawable(
                            ColorStateList.valueOf(context.getResourceColor(R.attr.colorControlHighlight)),
                            inset,
                            inset,
                        )
                    contentDescription = "${chapter.name}, ${context.getString(R.string.novel_current_chapter)}"
                } else {
                    typeface = Typeface.DEFAULT
                    setTextColor(
                        context.getResourceColor(
                            if (chapter.read) R.attr.colorOnSurfaceVariant else R.attr.colorOnSurface,
                        ),
                    )
                    background = holder.selectableBackground
                    contentDescription = null
                }
                // A background with insets replaces the padding: set it again
                setPadding(24.dpToPx, 12.dpToPx, 24.dpToPx, 12.dpToPx)
                setOnClickListener {
                    this@NovelContentsSheet.dismiss()
                    onChapterClick(chapter)
                }
            }
        }

        override fun getItemCount() = chapters.size
    }

    private class ChapterViewHolder(
        view: TextView,
        val selectableBackground: Drawable?,
    ) : RecyclerView.ViewHolder(view) {
        val textView: TextView = view
    }
}
// 8SIX <--
