package eu.kanade.tachiyomi.ui.reader.novel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.text.Layout
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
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
        layout.draw(canvas)
        canvas.restore()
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

    /** Text width: the list width without the side margins. */
    var textWidth = 0

    override fun getItemViewType(position: Int): Int =
        when (val item = getItem(position)) {
            is NovelReaderItem.Header -> TYPE_HEADER
            is NovelReaderItem.Block ->
                when (item.block) {
                    is NovelTextBlock -> TYPE_TEXT
                    is NovelImageBlock -> TYPE_IMAGE
                    is NovelRuleBlock -> TYPE_RULE
                }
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
        view.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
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
                        (view as NovelTextBlockView).set(layout, style.horizontalMargin, after)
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
        ) = oldItem == newItem
    }

    companion object {
        const val TYPE_TEXT = 1
        const val TYPE_IMAGE = 2
        const val TYPE_RULE = 3
        const val TYPE_HEADER = 4
        const val TYPE_LOADING = 5
        const val TYPE_ERROR = 6
        const val TYPE_END = 7

        fun dp(
            context: Context,
            value: Int,
        ) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).roundToInt()
    }
}
// 8SIX <--
