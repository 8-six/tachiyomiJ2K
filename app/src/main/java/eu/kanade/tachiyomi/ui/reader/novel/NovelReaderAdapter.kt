package eu.kanade.tachiyomi.ui.reader.novel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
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
import androidx.core.view.ViewCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.novel.document.ChapterFailure
import eu.kanade.tachiyomi.novel.document.ChapterFailureKind
import eu.kanade.tachiyomi.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.novel.document.NovelResourceResult
import eu.kanade.tachiyomi.novel.document.ResourceKey
import eu.kanade.tachiyomi.novel.highlight.NovelHighlight
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightColors
import eu.kanade.tachiyomi.novel.text.NovelBlock
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.novel.text.NovelTextKind
import eu.kanade.tachiyomi.novel.text.NovelTextualBlock
import kotlin.math.roundToInt

// 8SIX -->

internal fun ChapterFailure.messageFor(context: Context): String =
    context.getString(
        when (kind) {
            ChapterFailureKind.EMPTY -> R.string.novel_chapter_empty
            ChapterFailureKind.INVALID -> R.string.novel_chapter_invalid
            ChapterFailureKind.PROTECTED -> R.string.epub_drm_protected
            ChapterFailureKind.AUTHENTICATION -> R.string.novel_chapter_login_required
            ChapterFailureKind.CHALLENGE -> R.string.novel_chapter_blocked
            ChapterFailureKind.REMOVED -> R.string.novel_chapter_removed
            ChapterFailureKind.RATE_LIMITED -> R.string.novel_chapter_rate_limited
            ChapterFailureKind.UNAVAILABLE -> R.string.novel_chapter_unavailable
            ChapterFailureKind.TIMEOUT -> R.string.novel_chapter_timeout
            ChapterFailureKind.PLUGIN -> R.string.novel_chapter_plugin_error
        },
    )

/** A row of the novel reader. Rows of one chapter share its [chapterId]. */
internal sealed interface NovelReaderItem {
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
        val revision: String,
        val resources: Map<ResourceKey, NovelResourceResult.Reference>,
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
        val content: NovelChapterDocument,
        val resources: Map<ResourceKey, NovelResourceResult.Reference>,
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
internal class NovelTextBlockView(
    context: Context,
) : View(context) {
    var textLayout: NovelBlockLayout? = null
        private set
    var horizontalMargin = 0
        private set
    var spaceAfter = 0
        private set

    /** Offset of the block in the chapter text. */
    var blockStart = 0
        private set
    private var marks: List<NovelReaderAdapter.Mark> = emptyList()
    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markPath = Path()

    fun set(
        layout: NovelBlockLayout,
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

    /** Colored ranges drawn behind the text, in chapter offsets; the block starts at [blockStart]. */
    fun setMarks(
        blockStart: Int,
        marks: List<NovelReaderAdapter.Mark>,
    ) {
        if (blockStart == this.blockStart && marks == this.marks) return
        this.blockStart = blockStart
        this.marks = marks
        invalidate()
    }

    /** The chapter offset of the character at [x], [y] of this view. */
    fun offsetAt(
        x: Float,
        y: Float,
    ): Int? {
        val layout = textLayout ?: return null
        return blockStart + layout.offsetAt(x - horizontalMargin, y.coerceIn(0f, layout.height.toFloat()))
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
        layout.drawMarks(canvas, blockStart, marks, markPath, markPaint)
        layout.draw(canvas)
        canvas.restore()
    }
}

/** Draws one page: slices of the chapter's text layouts, rules, and a footer with the chapter and page number. */
internal class NovelPageView(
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
    private var marks: List<NovelReaderAdapter.Mark> = emptyList()
    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markPath = Path()

    /** Vertical writing: the page is drawn turned 90° clockwise, so lines run down and follow one another to the left. */
    private var vertical = false

    private fun layoutOf(
        item: NovelReaderItem.Page,
        blockIndex: Int,
        style: NovelReaderStyle,
    ): NovelBlockLayout? {
        val block = item.content.blocks[blockIndex] as? NovelTextualBlock ?: return null
        return renderer.layout(item.content.revision, blockIndex, block, textWidth, style, vertical, item.resources)
    }

    fun set(
        item: NovelReaderItem.Page,
        style: NovelReaderStyle,
        textWidth: Int,
        insetTop: Int,
        insetBottom: Int,
        marks: List<NovelReaderAdapter.Mark> = emptyList(),
    ) {
        this.item = item
        this.style = style
        this.textWidth = textWidth
        this.insetTop = insetTop
        this.insetBottom = insetBottom
        this.marks = marks
        vertical = item.content.vertical
        footerPaint.textSize = style.footerTextSize
        footerPaint.color = style.secondaryColor
        rulePaint.color = ColorUtils.setAlphaComponent(style.textColor, RULE_ALPHA)
        rulePaint.strokeWidth = resources.displayMetrics.density
        contentDescription =
            item.page.slices
                .filterIsInstance<NovelPaginator.TextSlice>()
                .joinToString(" ") { slice ->
                    layoutOf(item, slice.blockIndex, style)?.let {
                        it.text.subSequence(it.lineStart(slice.firstLine), it.lineStart(slice.endLine))
                    } ?: ""
                }
        invalidate()
    }

    /** The chapter offset of the text at [x], [y] of the page, or null when the page has no text. */
    fun offsetAt(
        x: Float,
        y: Float,
    ): Int? {
        val item = item ?: return null
        val style = style ?: return null
        // Into the coordinates of the text area, along and across the lines
        val along = if (vertical) y - insetTop else x - style.horizontalMargin
        val across = if (vertical) width - style.horizontalMargin - x else y - insetTop
        var bestDistance = Float.MAX_VALUE
        var best: Int? = null
        item.page.slices.forEach { slice ->
            if (slice !is NovelPaginator.TextSlice) return@forEach
            val block = item.content.blocks[slice.blockIndex]
            val layout = layoutOf(item, slice.blockIndex, style) ?: return@forEach
            val top = layout.lineTop(slice.firstLine)
            val sliceTop = slice.y.toFloat()
            val sliceBottom = sliceTop + layout.lineTop(slice.endLine) - top
            val distance =
                if (across < sliceTop) {
                    sliceTop - across
                } else if (across > sliceBottom) {
                    across - sliceBottom
                } else {
                    0f
                }
            if (distance >= bestDistance) return@forEach
            bestDistance = distance
            best = block.start + layout.offsetAt(along, across - sliceTop + top, slice.firstLine, slice.endLine)
        }
        return best
    }

    override fun onDraw(canvas: Canvas) {
        val item = item ?: return
        val style = style ?: return
        val left = style.horizontalMargin.toFloat()
        canvas.save()
        if (vertical) {
            canvas.translate(width - left, insetTop.toFloat())
            canvas.rotate(90f)
        } else {
            canvas.translate(left, insetTop.toFloat())
        }
        item.page.slices.forEach { slice ->
            when (slice) {
                is NovelPaginator.TextSlice -> {
                    val block = item.content.blocks[slice.blockIndex]
                    val layout = layoutOf(item, slice.blockIndex, style) ?: return@forEach
                    val top = layout.lineTop(slice.firstLine)
                    canvas.save()
                    canvas.translate(0f, (slice.y - top).toFloat())
                    canvas.clipRect(0, top, layout.width, layout.lineTop(slice.endLine))
                    layout.drawMarks(canvas, block.start, marks, markPath, markPaint)
                    layout.draw(canvas)
                    canvas.restore()
                }
                is NovelPaginator.RuleSlice -> {
                    val y = slice.y + slice.height / 2f
                    val half = RULE_WIDTH * resources.displayMetrics.density / 2
                    canvas.drawLine(textWidth / 2f - half, y, textWidth / 2f + half, y, rulePaint)
                }
            }
        }
        canvas.restore()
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

internal class NovelReaderAdapter(
    private val renderer: NovelTextRenderer,
    private val listener: Listener,
) : ListAdapter<NovelReaderItem, RecyclerView.ViewHolder>(Diff) {
    interface Listener {
        fun onRetry(chapterId: Long)

        fun onOpenChapter(chapter: Chapter)

        fun onImageClick(url: String)
    }

    var style: NovelReaderStyle? = null

    /** A range of a chapter's text. */
    data class Highlight(
        val chapterId: Long,
        val start: Int,
        val end: Int,
    )

    /** A colored range in chapter offsets. */
    data class Mark(
        val start: Int,
        val end: Int,
        val color: Int,
    )

    /** A search result shown for a moment. */
    var highlight: Highlight? = null
    var highlightColor: Int = 0

    /** The passage being selected to highlight. */
    var selection: Highlight? = null
    var selectionColor: Int = 0

    /** Saved highlights by chapter. */
    var saved: Map<Long, List<NovelHighlight>> = emptyMap()

    /** What to draw over [chapterId]'s text from [start] until [end]: saved highlights, then the selection and search. */
    fun marksFor(
        chapterId: Long,
        start: Int = 0,
        end: Int = Int.MAX_VALUE,
    ): List<Mark> {
        val marks = mutableListOf<Mark>()
        saved[chapterId]?.forEach {
            if (it.end > start && it.start < end) {
                marks += Mark(it.start, it.end, ColorUtils.setAlphaComponent(NovelHighlightColors.of(it.color).argb, SAVED_ALPHA))
            }
        }
        listOf(selection to selectionColor, highlight to highlightColor).forEach { (range, color) ->
            if (range != null && range.chapterId == chapterId && range.end > start && range.start < end) {
                marks += Mark(range.start, range.end, color)
            }
        }
        return marks
    }

    /** Text width: the list width without the side margins. */
    var textWidth = 0

    /** Paged mode, vertical writing: the length of a column, the height text can fill on a page. */
    var verticalTextWidth = 0

    /** Paged mode: every row fills the screen, and pages leave room for the system bars. */
    var paged = false
    var pageInsetTop = 0
    var pageInsetBottom = 0

    override fun getItemViewType(position: Int): Int =
        when (val item = getItem(position)) {
            is NovelReaderItem.Header -> TYPE_HEADER
            is NovelReaderItem.Block ->
                when (item.block) {
                    is NovelTextualBlock -> TYPE_TEXT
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
                        setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleSmall)
                        ViewCompat.setAccessibilityHeading(this, true)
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
                    setPadding(dp(context, 24), 0, dp(context, 24), 0)
                    accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
                },
            )
            addView(
                MaterialButton(context).apply {
                    id = R.id.button
                    minimumHeight = dp(context, 48)
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(context, 8)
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
                    is NovelTextualBlock -> {
                        val layout = renderer.layout(item.revision, item.index, block, textWidth, style, resources = item.resources)
                        val after =
                            when {
                                item.last -> style.verticalMargin * 2
                                (block as? NovelTextBlock)?.kind == NovelTextKind.HEADING -> style.paragraphSpacing * 2
                                else -> style.paragraphSpacing
                            }
                        val textView = view as NovelTextBlockView
                        textView.set(layout, style.horizontalMargin, after)
                        textView.setMarks(block.start, marksFor(item.chapterId, block.start, block.end))
                    }
                    is NovelImageBlock -> {
                        view as ImageView
                        view.updatePadding(style.horizontalMargin, 0, style.horizontalMargin, style.paragraphSpacing)
                        view.contentDescription = block.alt
                        val resource = item.resources[block.resource]
                        view.load(resource?.uri) { resource?.headers?.let(::headers) }
                        view.setOnClickListener(
                            resource
                                ?.uri
                                ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                                ?.let { uri -> View.OnClickListener { listener.onImageClick(uri) } },
                        )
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
                    val resource = item.resources[block.resource]
                    view.load(resource?.uri) { resource?.headers?.let(::headers) }
                } else {
                    val width = if (item.content.vertical) verticalTextWidth else textWidth
                    (view as NovelPageView).set(item, style, width, pageInsetTop, pageInsetBottom, marksFor(item.chapterId))
                }
            }
            is NovelReaderItem.Loading -> Unit
            is NovelReaderItem.Error -> {
                view.findViewById<TextView>(R.id.title).apply {
                    text = item.message
                    setTextColor(style.textColor)
                }
                view.findViewById<MaterialButton>(R.id.button).apply {
                    text = context.getString(R.string.novel_reload_chapter)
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
        private const val SAVED_ALPHA = 0x66

        fun dp(
            context: Context,
            value: Int,
        ) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).roundToInt()
    }
}
// 8SIX <--
