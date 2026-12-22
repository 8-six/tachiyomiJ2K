package eu.kanade.tachiyomi.ui.reader.novel

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.databinding.NovelHighlightsListSheetBinding
import eu.kanade.tachiyomi.novel.highlight.NovelHighlight
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightColors
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightRepository
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.getResourceDrawable
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog

// 8SIX -->

/**
 * All the highlights of the series, grouped by chapter in reading order. Tapping a highlight closes the sheet
 * and opens it; the button at the end exports everything as Markdown.
 */
class NovelHighlightsListSheet(
    activity: Activity,
    private val entries: List<NovelHighlightRepository.Entry>,
    private val onOpen: (NovelHighlight) -> Unit,
    private val onExport: () -> Unit,
) : E2EBottomSheetDialog<NovelHighlightsListSheetBinding>(activity) {
    private val rows: List<Row> = buildRows()

    override fun createBinding(inflater: LayoutInflater) = NovelHighlightsListSheetBinding.inflate(inflater)

    init {
        recyclerView = binding.list
        binding.list.adapter = HighlightsAdapter()

        // Room for the navigation bar under the last row (or under the empty state)
        val navigationBar =
            ViewCompat
                .getRootWindowInsets(activity.window.decorView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        binding.list.updatePadding(bottom = binding.list.paddingBottom + navigationBar + 8.dpToPx)
        binding.empty.updatePadding(bottom = binding.empty.paddingBottom + navigationBar)
        if (entries.isEmpty()) {
            binding.empty.visibility = View.VISIBLE
            binding.list.visibility = View.GONE
            binding.exportButton.visibility = View.GONE
        }
        binding.exportButton.setOnClickListener { onExport() }

        sheetBehavior.peekHeight = context.resources.displayMetrics.heightPixels * 60 / 100
        sheetBehavior.skipCollapsed = false
    }

    private fun buildRows(): List<Row> {
        val result = mutableListOf<Row>()
        var lastChapterId: Long? = null
        var first = true
        for (entry in entries) {
            if (first || entry.highlight.chapterId != lastChapterId) {
                result += Row.Header(entry.chapterName)
                lastChapterId = entry.highlight.chapterId
                first = false
            }
            result += Row.Highlight(entry)
        }
        return result
    }

    private sealed interface Row {
        data class Header(
            val chapterName: String,
        ) : Row

        data class Highlight(
            val entry: NovelHighlightRepository.Entry,
        ) : Row
    }

    private inner class HighlightsAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemViewType(position: Int): Int =
            when (rows[position]) {
                is Row.Header -> NovelHighlightsListSheet.TYPE_HEADER
                is Row.Highlight -> NovelHighlightsListSheet.TYPE_HIGHLIGHT
            }

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): RecyclerView.ViewHolder =
            if (viewType == NovelHighlightsListSheet.TYPE_HEADER) {
                createHeaderViewHolder(parent)
            } else {
                createHighlightViewHolder(parent)
            }

        override fun onBindViewHolder(
            holder: RecyclerView.ViewHolder,
            position: Int,
        ) {
            when (val row = rows[position]) {
                is Row.Header -> (holder as HeaderViewHolder).textView.text = row.chapterName
                is Row.Highlight -> bindHighlight(holder as HighlightViewHolder, row.entry)
            }
        }

        override fun getItemCount() = rows.size

        private fun createHeaderViewHolder(parent: ViewGroup): HeaderViewHolder {
            val textView =
                TextView(parent.context).apply {
                    layoutParams =
                        RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                    setPadding(28.dpToPx, 16.dpToPx, 28.dpToPx, 4.dpToPx)
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleSmall)
                    setTextColor(context.getResourceColor(R.attr.colorPrimary))
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    ViewCompat.setAccessibilityHeading(this, true)
                }
            return HeaderViewHolder(textView)
        }

        private fun createHighlightViewHolder(parent: ViewGroup): HighlightViewHolder {
            val rowContext = parent.context
            val bar =
                View(rowContext).apply {
                    background =
                        GradientDrawable().apply {
                            cornerRadius = 2.dpToPx.toFloat()
                        }
                }
            val passage =
                TextView(rowContext).apply {
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
                    setTextColor(context.getResourceColor(R.attr.colorOnSurface))
                    maxLines = 3
                    ellipsize = TextUtils.TruncateAt.END
                }
            val note =
                TextView(rowContext).apply {
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodySmall)
                    setTextColor(context.getResourceColor(R.attr.colorOnSurfaceVariant))
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                }
            val column =
                LinearLayout(rowContext).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(
                        passage,
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ),
                    )
                    addView(
                        note,
                        LinearLayout
                            .LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ).apply { topMargin = 4.dpToPx },
                    )
                }
            val row =
                LinearLayout(rowContext).apply {
                    layoutParams =
                        RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = 56.dpToPx
                    setPadding(28.dpToPx, 12.dpToPx, 24.dpToPx, 12.dpToPx)
                    background = rowContext.getResourceDrawable(R.attr.selectableItemBackground)
                    isClickable = true
                    addView(
                        bar,
                        LinearLayout.LayoutParams(4.dpToPx, ViewGroup.LayoutParams.MATCH_PARENT),
                    )
                    addView(
                        column,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginStart = 12.dpToPx
                        },
                    )
                }
            return HighlightViewHolder(row, bar, passage, note)
        }

        private fun bindHighlight(
            holder: HighlightViewHolder,
            entry: NovelHighlightRepository.Entry,
        ) {
            val highlight = entry.highlight
            holder.bar.background =
                GradientDrawable().apply {
                    cornerRadius = 2.dpToPx.toFloat()
                    setColor(NovelHighlightColors.of(highlight.color).argb)
                }
            holder.passage.text = highlight.text
            val note = highlight.note
            if (note.isNullOrBlank()) {
                holder.note.visibility = View.GONE
                holder.note.text = null
                holder.itemView.contentDescription = highlight.text
            } else {
                holder.note.visibility = View.VISIBLE
                holder.note.text = note
                holder.itemView.contentDescription = "${highlight.text}, $note"
            }
            holder.itemView.setOnClickListener {
                dismiss()
                onOpen(highlight)
            }
        }
    }

    private class HeaderViewHolder(
        val textView: TextView,
    ) : RecyclerView.ViewHolder(textView)

    private class HighlightViewHolder(
        view: View,
        val bar: View,
        val passage: TextView,
        val note: TextView,
    ) : RecyclerView.ViewHolder(view)

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_HIGHLIGHT = 1
    }
}
// 8SIX <--
