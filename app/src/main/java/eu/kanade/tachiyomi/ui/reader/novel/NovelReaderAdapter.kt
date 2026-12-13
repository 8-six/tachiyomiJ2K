package eu.kanade.tachiyomi.ui.reader.novel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.text.Layout
import android.text.TextPaint
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.novel.text.NovelBlock
import eu.kanade.tachiyomi.novel.text.NovelChapterContent
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.novel.text.NovelTextKind
import okhttp3.Headers
import kotlin.math.roundToInt

// 8SIX -->

/** A row of the novel reader. Rows of one chapter share its [chapterId]. */
sealed interface NovelReaderItem {
    val chapterId: Long
    val key: String

    data class Header(
        val chapter: Chapter,
    ) : NovelReaderItem {
        override val chapterId get() = chapter.id!!
        override val key get() = "h$chapterId"
    }

    data class Block(
        override val chapterId: Long,
        val index: Int,
        val block: NovelBlock,
        /** The chapter's last block: reaching its end finishes the chapter. */
        val last: Boolean,
    ) : NovelReaderItem {
        override val key get() = "b$chapterId:$index"
    }

    data class Loading(
        override val chapterId: Long,
    ) : NovelReaderItem {
        override val key get() = "l$chapterId"
    }

    data class Error(
        override val chapterId: Long,
        val message: String,
    ) : NovelReaderItem {
        override val key get() = "e$chapterId"
    }

    /** A page of a chapter in paged mode. */
    class Page(
        override val chapterId: Long,
        val chapterName: String,
        val index: Int,
        val total: Int,
        val page: NovelPaginator.Page,
        val content: NovelChapterContent,
    ) : NovelReaderItem {
        override val key get() = "p$chapterId:$index"
        val last get() = index == total - 1
    }

    /** The end of the chapter in one-chapter mode, or of the last chapter: a button to the next one. */
    data class End(
        override val chapterId: Long,
        val next: Chapter?,
    ) : NovelReaderItem {
        override val key get() = "n$chapterId"
    }
}

/** Draws a precomputed [Layout] with the reader's margins and the space after a paragraph. */
class NovelTextBlockView(
    context: Context,
) : View(context) {
    var textLayout: Layout? = null
        private set
    var horizontalMargin = 0
        private set
    var spaceAfter = 0
        private set
    private var highlightStart = -1
    private var highlightEnd = -1
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPath = Path()

    fun set(
        layout: Layout,
        horizontalMargin: Int,
        spaceAfter: Int,
    ) {
        val resize = layout.height != textLayout?.height || spaceAfter != this.spaceAfter
        textLayout = layout
        this.horizontalMargin = horizontalMargin
        this.spaceAfter = spaceAfter
        contentDescription = layout.text
        if (resize) requestLayout()
        invalidate()
    }

    /** Temporary highlight over [start] until [end] of the block's text; an empty or reversed range clears it. */
    fun setHighlight(
        start: Int,
        end: Int,
        color: Int,
    ) {
        if (start >= end) {
            highlightStart = -1
            highlightEnd = -1
        } else {
            highlightStart = start
            highlightEnd = end
            highlightPaint.color = color
        }
        invalidate()
    }

    override fun onMeasure(
        widthMeasureSpec: Int,
        heightMeasureSpec: Int,
    ) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (textLayout?.height ?: 0) + spaceAfter)
    }

    override fun onDraw(canvas: Canvas) {
        val layout = textLayout ?: return
        canvas.save()
        canvas.translate(horizontalMargin.toFloat(), 0f)
        val start = highlightStart.coerceIn(0, layout.text.length)
        val end = highlightEnd.coerceIn(0, layout.text.length)
        if (start < end) {
            layout.getSelectionPath(start, end, highlightPath)
            canvas.drawPath(highlightPath, highlightPaint)
        }
        layout.draw(canvas)
        canvas.restore()
    }
}

/** Draws one page: slices of the chapter's text layouts, rules, and a footer with the chapter and page number. */
class NovelPageView(
    context: Context,
    private val renderer: NovelTextRenderer,
) : View(context) {
    private var item: NovelReaderItem.Page? = null
    private var style: NovelReaderStyle? = null
    private var textWidth = 0
    private var insetTop = 0
    private var insetBottom = 0
    private val footerPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG)
    private val rulePaint = android.graphics.Paint()
    private var highlight: NovelReaderAdapter.Highlight? = null
    private var highlightColor = 0
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPath = Path()

    fun set(
        item: NovelReaderItem.Page,
        style: NovelReaderStyle,
        textWidth: Int,
        insetTop: Int,
        insetBottom: Int,
        highlight: NovelReaderAdapter.Highlight? = null,
        highlightColor: Int = 0,
    ) {
        this.item = item
        this.style = style
        this.textWidth = textWidth
        this.insetTop = insetTop
        this.insetBottom = insetBottom
        this.highlight = highlight
        this.highlightColor = highlightColor
        footerPaint.textSize = style.footerTextSize
        footerPaint.color = style.secondaryColor
        rulePaint.color = ColorUtils.setAlphaComponent(style.textColor, RULE_ALPHA)
        rulePaint.strokeWidth = resources.displayMetrics.density
        contentDescription =
            item.page.slices
                .filterIsInstance<NovelPaginator.TextSlice>()
                .joinToString(" ") { slice ->
                    val block = item.content.blocks[slice.blockIndex] as NovelTextBlock
                    renderer.layout(item.chapterId, slice.blockIndex, block, textWidth, style).let {
                        it.text.subSequence(it.getLineStart(slice.firstLine), it.getLineStart(slice.endLine))
                    }
                }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val item = item ?: return
        val style = style ?: return
        val left = style.horizontalMargin.toFloat()
        item.page.slices.forEach { slice ->
            when (slice) {
                is NovelPaginator.TextSlice -> {
                    val block = item.content.blocks[slice.blockIndex] as? NovelTextBlock ?: return@forEach
                    val layout = renderer.layout(item.chapterId, slice.blockIndex, block, textWidth, style)
                    val top = layout.getLineTop(slice.firstLine)
                    canvas.save()
                    canvas.translate(left, (insetTop + slice.y - top).toFloat())
                    canvas.clipRect(0, top, layout.width, layout.getLineTop(slice.endLine))
                    val highlight = highlight
                    timber.log.Timber.d(
                        "HL page %s slice %d block %d..%d hl %s",
                        item.index,
                        slice.blockIndex,
                        block.start,
                        block.end,
                        highlight,
                    )
                    if (highlight != null && highlight.chapterId == item.chapterId) {
                        val limit = minOf(block.length, layout.text.length)
                        val start = (highlight.start - block.start).coerceIn(0, limit)
                        val end = (highlight.end - block.start).coerceIn(0, limit)
                        if (start < end) {
                            highlightPaint.color = highlightColor
                            layout.getSelectionPath(start, end, highlightPath)
                            canvas.drawPath(highlightPath, highlightPaint)
                        }
                    }
                    layout.draw(canvas)
                    canvas.restore()
                }
                is NovelPaginator.RuleSlice -> {
                    val y = insetTop + slice.y + slice.height / 2f
                    val half = RULE_WIDTH * resources.displayMetrics.density / 2
                    canvas.drawLine(width / 2f - half, y, width / 2f + half, y, rulePaint)
                }
            }
        }
        val baseline = height - insetBottom + style.footerHeight - footerPaint.descent()
        val number = "${item.index + 1} / ${item.total}"
        val numberWidth = footerPaint.measureText(number)
        canvas.drawText(number, width - left - numberWidth, baseline, footerPaint)
        val name =
            android.text.TextUtils.ellipsize(
                item.chapterName,
                footerPaint,
                (width - 2 * left - numberWidth - style.footerHeight).coerceAtLeast(0f),
                android.text.TextUtils.TruncateAt.END,
            )
        canvas.drawText(name, 0, name.length, left, baseline, footerPaint)
    }

    private companion object {
        const val RULE_ALPHA = 0x4D
        const val RULE_WIDTH = 96
    }
}

class NovelReaderAdapter(
    private val renderer: NovelTextRenderer,
    private val listener: Listener,
) : ListAdapter<NovelReaderItem, RecyclerView.ViewHolder>(Diff) {
    interface Listener {
        fun onRetry(chapterId: Long)

        fun onOpenChapter(chapter: Chapter)

        fun onImageClick(url: String)
    }

    var style: NovelReaderStyle? = null
    var headers: Headers? = null

    /** A temporary search highlight: offsets into the chapter's text, drawn until it is cleared. */
    data class Highlight(
        val chapterId: Long,
        val start: Int,
        val end: Int,
    )

    var highlight: Highlight? = null
    var highlightColor: Int = 0

    /** Text width: the list width without the side margins. */
    var textWidth = 0

    /** Paged mode: every row fills the screen, and pages leave room for the system bars. */
    var paged = false
    var pageInsetTop = 0
    var pageInsetBottom = 0

    override fun getItemViewType(position: Int): Int =
        when (val item = getItem(position)) {
            is NovelReaderItem.Header -> TYPE_HEADER
            is NovelReaderItem.Block ->
                when (item.block) {
                    is NovelTextBlock -> TYPE_TEXT
                    is NovelImageBlock -> TYPE_IMAGE
                    is NovelRuleBlock -> TYPE_RULE
                }
            is NovelReaderItem.Page -> if (item.page.image != null) TYPE_PAGE_IMAGE else TYPE_PAGE
            is NovelReaderItem.Loading -> TYPE_LOADING
            is NovelReaderItem.Error -> TYPE_ERROR
            is NovelReaderItem.End -> TYPE_END
        }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        val context = parent.context
        val view: View =
            when (viewType) {
                TYPE_TEXT -> NovelTextBlockView(context)
                TYPE_PAGE -> NovelPageView(context, renderer)
                TYPE_PAGE_IMAGE ->
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }
                TYPE_IMAGE ->
                    ImageView(context).apply {
                        adjustViewBounds = true
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        minimumHeight = dp(context, 120)
                    }
                TYPE_RULE ->
                    FrameLayout(context).apply {
                        addView(
                            View(context).apply { alpha = 0.3f },
                            FrameLayout.LayoutParams(dp(context, 96), dp(context, 1), Gravity.CENTER),
                        )
                    }
                TYPE_HEADER ->
                    TextView(context).apply {
                        setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelLarge)
                        gravity = Gravity.CENTER
                    }
                TYPE_LOADING ->
                    FrameLayout(context).apply {
                        addView(
                            CircularProgressIndicator(context).apply { isIndeterminate = true },
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                Gravity.CENTER,
                            ),
                        )
                        minimumHeight = dp(context, 160)
                    }
                else -> messageView(context)
            }
        val height = if (paged) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT
        view.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
        return object : RecyclerView.ViewHolder(view) {}
    }

    /** A message with a button under it, for errors and chapter ends. */
    private fun messageView(context: Context) =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumHeight = dp(context, 200)
            addView(
                TextView(context).apply {
                    id = R.id.title
                    gravity = Gravity.CENTER
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge)
                },
            )
            addView(
                MaterialButton(context).apply { id = R.id.button },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(context, 12)
                },
            )
        }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        val style = style ?: return
        val view = holder.itemView
        val context = view.context
        when (val item = getItem(position)) {
            is NovelReaderItem.Header -> {
                view as TextView
                view.text = item.chapter.name
                view.setTextColor(style.secondaryColor)
                view.updatePadding(style.horizontalMargin, style.verticalMargin * 2, style.horizontalMargin, style.verticalMargin * 2)
            }
            is NovelReaderItem.Block ->
                when (val block = item.block) {
                    is NovelTextBlock -> {
                        val layout = renderer.layout(item.chapterId, item.index, block, textWidth, style)
                        val after =
                            when {
                                item.last -> style.verticalMargin * 2
                                block.kind == NovelTextKind.HEADING -> style.paragraphSpacing * 2
                                else -> style.paragraphSpacing
                            }
                        val textView = view as NovelTextBlockView
                        textView.set(layout, style.horizontalMargin, after)
                        val highlight = highlight?.takeIf { it.chapterId == item.chapterId }
                        if (highlight == null) {
                            textView.setHighlight(0, 0, highlightColor)
                        } else {
                            val start = maxOf(highlight.start, block.start)
                            val end = minOf(highlight.end, block.end)
                            textView.setHighlight(
                                (start - block.start).coerceIn(0, block.length),
                                (end - block.start).coerceIn(0, block.length),
                                highlightColor,
                            )
                        }
                    }
                    is NovelImageBlock -> {
                        view as ImageView
                        view.updatePadding(style.horizontalMargin, 0, style.horizontalMargin, style.paragraphSpacing)
                        view.contentDescription = block.alt
                        view.load(block.url) { headers?.let(::headers) }
                        view.setOnClickListener { listener.onImageClick(block.url) }
                    }
                    is NovelRuleBlock -> {
                        view.minimumHeight = style.paragraphSpacing * 3
                        (view as FrameLayout).getChildAt(0).setBackgroundColor(style.textColor)
                    }
                }
            is NovelReaderItem.Page -> {
                val image = item.page.image
                if (image != null) {
                    val block = item.content.blocks[image] as NovelImageBlock
                    view as ImageView
                    view.setPadding(style.horizontalMargin, pageInsetTop, style.horizontalMargin, pageInsetBottom)
                    view.contentDescription = block.alt
                    view.load(block.url) { headers?.let(::headers) }
                } else {
                    (view as NovelPageView).set(item, style, textWidth, pageInsetTop, pageInsetBottom, highlight, highlightColor)
                }
            }
            is NovelReaderItem.Loading -> Unit
            is NovelReaderItem.Error -> {
                view.findViewById<TextView>(R.id.title).apply {
                    text = item.message
                    setTextColor(style.textColor)
                }
                view.findViewById<MaterialButton>(R.id.button).apply {
                    text = context.getString(R.string.retry)
                    setOnClickListener { listener.onRetry(item.chapterId) }
                }
            }
            is NovelReaderItem.End -> {
                view.findViewById<TextView>(R.id.title).apply {
                    text =
                        item.next?.let { context.getString(R.string.next_title) + " " + it.name }
                            ?: context.getString(R.string.no_more_chapters)
                    setTextColor(style.textColor)
                    updatePadding(style.horizontalMargin, 0, style.horizontalMargin, 0)
                }
                view.findViewById<MaterialButton>(R.id.button).apply {
                    visibility = if (item.next != null) View.VISIBLE else View.GONE
                    text = context.getString(R.string.next_chapter)
                    setOnClickListener { item.next?.let(listener::onOpenChapter) }
                }
            }
        }
    }

    private object Diff : DiffUtil.ItemCallback<NovelReaderItem>() {
        override fun areItemsTheSame(
            oldItem: NovelReaderItem,
            newItem: NovelReaderItem,
        ) = oldItem.key == newItem.key

        override fun areContentsTheSame(
            oldItem: NovelReaderItem,
            newItem: NovelReaderItem,
        ) = if (oldItem is NovelReaderItem.Page && newItem is NovelReaderItem.Page) {
            // Contents are compared by identity: a chapter's pages are only rebuilt with a new paging
            oldItem.page === newItem.page && oldItem.total == newItem.total
        } else {
            oldItem == newItem
        }
    }

    companion object {
        const val TYPE_TEXT = 1
        const val TYPE_IMAGE = 2
        const val TYPE_RULE = 3
        const val TYPE_HEADER = 4
        const val TYPE_LOADING = 5
        const val TYPE_ERROR = 6
        const val TYPE_END = 7
        const val TYPE_PAGE = 8
        const val TYPE_PAGE_IMAGE = 9

        fun dp(
            context: Context,
            value: Int,
        ) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).roundToInt()
    }
}
// 8SIX <--
