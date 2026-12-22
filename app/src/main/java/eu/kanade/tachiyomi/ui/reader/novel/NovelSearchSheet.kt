package eu.kanade.tachiyomi.ui.reader.novel

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.databinding.NovelReaderSearchSheetBinding
import eu.kanade.tachiyomi.novel.text.NovelTextSearch
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.getResourceDrawable
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog

// 8SIX -->

/**
 * Search in the current chapter: results appear as the user types, and tapping one dismisses the sheet and
 * jumps to the match.
 */
class NovelSearchSheet(
    activity: Activity,
    text: String,
    initialQuery: String,
    private val onQueryChange: (String) -> Unit,
    private val onResultClick: (NovelTextSearch.Match) -> Unit,
) : E2EBottomSheetDialog<NovelReaderSearchSheetBinding>(activity) {
    private val search = NovelTextSearch(text)
    private val resultsAdapter = ResultAdapter()

    override var recyclerView: RecyclerView? = binding.results

    override fun createBinding(inflater: LayoutInflater) = NovelReaderSearchSheetBinding.inflate(inflater)

    private val searchRunnable =
        Runnable {
            runSearch(
                binding.searchField.text
                    ?.toString()
                    .orEmpty(),
            )
        }

    init {
        // Room for the navigation bar under the last result
        val navigationBar =
            ViewCompat
                .getRootWindowInsets(activity.window.decorView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        binding.results.updatePadding(bottom = binding.results.paddingBottom + navigationBar)
        binding.results.adapter = resultsAdapter
        // A full-height sheet that keeps its size while results come and go; the keyboard resizes it.
        // It stops below the status bar, so the drag handle and the field never sit under the clock
        val statusBar =
            ViewCompat
                .getRootWindowInsets(activity.window.decorView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars())
                ?.top ?: 0
        val sheet = binding.root.parent as View
        val coordinator = sheet.parent as View
        sheet.updateLayoutParams { height = activity.window.decorView.height - statusBar }
        val fitBelowStatusBar =
            View.OnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
                val height = bottom - top - statusBar
                if (sheet.layoutParams.height != height) sheet.post { sheet.updateLayoutParams { this.height = height } }
            }
        coordinator.addOnLayoutChangeListener(fitBelowStatusBar)
        setOnDismissListener { coordinator.removeOnLayoutChangeListener(fitBelowStatusBar) }
        sheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheetBehavior.skipCollapsed = true
        window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE,
        )
        binding.searchField.setText(initialQuery)
        binding.searchField.setSelection(binding.searchField.text?.length ?: 0)
        binding.searchField.doAfterTextChanged { editable ->
            val query = editable?.toString().orEmpty()
            onQueryChange(query)
            binding.searchField.removeCallbacks(searchRunnable)
            binding.searchField.postDelayed(searchRunnable, SEARCH_DELAY_MS)
        }
        binding.searchField.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(binding.searchField.windowToken, 0)
                true
            } else {
                false
            }
        }
        onQueryChange(initialQuery)
        runSearch(initialQuery)
        binding.searchField.post { binding.searchField.requestFocus() }
    }

    override fun dismiss() {
        binding.searchField.removeCallbacks(searchRunnable)
        super.dismiss()
    }

    private fun runSearch(query: String) {
        val matches = if (query.isBlank()) emptyList() else search.find(query)
        resultsAdapter.submit(matches)
        when {
            query.isBlank() -> {
                binding.count.text = ""
                binding.count.visibility = View.GONE
            }
            matches.isEmpty() -> {
                binding.count.visibility = View.VISIBLE
                binding.count.text = context.getString(R.string.novel_search_no_results)
            }
            else -> {
                binding.count.visibility = View.VISIBLE
                binding.count.text =
                    if (matches.size >= NovelTextSearch.MAX_MATCHES) {
                        context.getString(R.string.novel_search_results_more, NovelTextSearch.MAX_MATCHES)
                    } else {
                        context.resources.getQuantityString(R.plurals.novel_search_results, matches.size, matches.size)
                    }
            }
        }
    }

    private inner class ResultAdapter : RecyclerView.Adapter<ResultViewHolder>() {
        private var matches: List<NovelTextSearch.Match> = emptyList()

        fun submit(value: List<NovelTextSearch.Match>) {
            matches = value
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): ResultViewHolder {
            val textView =
                TextView(parent.context).apply {
                    layoutParams =
                        RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                    minimumHeight = NovelReaderAdapter.dp(context, 56)
                    // One-line and two-line results line up in rows of the same height
                    gravity = Gravity.CENTER_VERTICAL
                    setPaddingRelative(
                        NovelReaderAdapter.dp(context, 24),
                        NovelReaderAdapter.dp(context, 12),
                        NovelReaderAdapter.dp(context, 24),
                        NovelReaderAdapter.dp(context, 12),
                    )
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
                    setTextColor(context.getResourceColor(R.attr.colorOnSurface))
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    background = context.getResourceDrawable(R.attr.selectableItemBackground)
                }
            return ResultViewHolder(textView)
        }

        override fun onBindViewHolder(
            holder: ResultViewHolder,
            position: Int,
        ) {
            val match = matches[position]
            val snippet = search.snippet(match)
            val text = SpannableStringBuilder(snippet.text)
            val start = snippet.matchStart.coerceIn(0, text.length)
            val end = snippet.matchEnd.coerceIn(start, text.length)
            if (start < end) {
                val background = context.getResourceColor(R.attr.colorTertiaryContainer)
                val foreground = context.getResourceColor(R.attr.colorOnTertiaryContainer)
                text.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                text.setSpan(BackgroundColorSpan(background), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                text.setSpan(ForegroundColorSpan(foreground), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            holder.textView.text = text
            holder.itemView.setOnClickListener {
                dismiss()
                onResultClick(match)
            }
        }

        override fun getItemCount() = matches.size
    }

    private class ResultViewHolder(
        val textView: TextView,
    ) : RecyclerView.ViewHolder(textView)

    private companion object {
        const val SEARCH_DELAY_MS = 150L
    }
}
// 8SIX <--
