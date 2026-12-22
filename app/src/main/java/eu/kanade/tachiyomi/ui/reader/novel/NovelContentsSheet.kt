package eu.kanade.tachiyomi.ui.reader.novel

import android.app.Activity
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.databinding.NovelReaderContentsSheetBinding
import eu.kanade.tachiyomi.databinding.ReaderChapterItemBinding
import eu.kanade.tachiyomi.util.chapter.ChapterUtil
import eu.kanade.tachiyomi.util.system.dpToPx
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

    /** Rows in the manga reader's chapter list style: name, date and scanlator, read state as color. */
    private inner class ChaptersAdapter : RecyclerView.Adapter<ChapterViewHolder>() {
        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): ChapterViewHolder {
            val binding = ReaderChapterItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            // Novel chapter names are long: let the row grow instead of cutting the name at one line
            binding.root.updateLayoutParams { height = ViewGroup.LayoutParams.WRAP_CONTENT }
            binding.root.minHeight = 60.dpToPx
            binding.chapterTitle.maxLines = 2
            binding.bookmarkButton.isClickable = false
            binding.bookmarkButton.isFocusable = false
            binding.bookmarkButton.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            return ChapterViewHolder(binding)
        }

        override fun onBindViewHolder(
            holder: ChapterViewHolder,
            position: Int,
        ) {
            val chapter = chapters[position]
            val isCurrent = chapter.id != null && chapter.id == currentChapterId
            val color = ChapterUtil.chapterColor(context, chapter)
            val style = if (isCurrent) Typeface.BOLD_ITALIC else Typeface.NORMAL
            val subtitle = listOfNotNull(ChapterUtil.relativeDate(chapter), chapter.scanlator?.takeIf { it.isNotBlank() })

            with(holder.binding) {
                chapterTitle.text = chapter.name
                chapterTitle.setTypeface(null, style)
                chapterTitle.setTextColor(color)
                chapterSubtitle.text = subtitle.joinToString(" • ")
                chapterSubtitle.isVisible = subtitle.isNotEmpty()
                chapterSubtitle.setTypeface(null, style)
                chapterSubtitle.setTextColor(color)
                bookmarkButton.isInvisible = !chapter.bookmark
                bookmarkImage.setImageResource(R.drawable.ic_bookmark_24dp)
                DrawableCompat.setTint(bookmarkImage.drawable.mutate(), ChapterUtil.bookmarkColor(context, chapter))
                root.isActivated = isCurrent
                root.contentDescription =
                    if (isCurrent) "${chapter.name}, ${context.getString(R.string.novel_current_chapter)}" else null
                root.setOnClickListener {
                    this@NovelContentsSheet.dismiss()
                    onChapterClick(chapter)
                }
            }
        }

        override fun getItemCount() = chapters.size
    }

    private class ChapterViewHolder(
        val binding: ReaderChapterItemBinding,
    ) : RecyclerView.ViewHolder(binding.root)
}
// 8SIX <--
