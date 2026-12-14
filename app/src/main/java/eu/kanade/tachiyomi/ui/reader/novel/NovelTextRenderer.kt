package eu.kanade.tachiyomi.ui.reader.novel

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AlignmentSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.QuoteSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.util.LruCache
import android.util.TypedValue
import androidx.core.graphics.ColorUtils
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.novel.document.InlinePayload
import eu.kanade.tachiyomi.novel.document.NovelResourceResult
import eu.kanade.tachiyomi.novel.document.ResourceKey
import eu.kanade.tachiyomi.novel.text.NovelAlign
import eu.kanade.tachiyomi.novel.text.NovelBionic
import eu.kanade.tachiyomi.novel.text.NovelStyle
import eu.kanade.tachiyomi.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.novel.text.NovelTextKind
import eu.kanade.tachiyomi.novel.text.NovelTextualBlock
import eu.kanade.tachiyomi.novel.text.NovelVerticalText
import eu.kanade.tachiyomi.util.system.getResourceColor
import kotlin.math.roundToInt

// 8SIX -->

private fun readableColor(
    color: Int,
    background: Int,
): Int {
    val opaque = ColorUtils.setAlphaComponent(background, 255)
    if (ColorUtils.calculateContrast(color, opaque) >= 4.5) return color
    return if (ColorUtils.calculateContrast(Color.BLACK, opaque) >= 4.5) Color.BLACK else Color.WHITE
}

/** How novel text looks, in pixels and colors for the current screen. Equal styles give equal layouts. */
data class NovelReaderStyle(
    val textSize: Float,
    val lineHeight: Float,
    /** In ems. */
    val letterSpacing: Float,
    val paragraphSpacing: Int,
    val paragraphIndent: Int,
    val horizontalMargin: Int,
    val verticalMargin: Int,
    val justify: Boolean,
    val hyphenation: Boolean,
    val bionic: Boolean,
    val typeface: Typeface,
    val textColor: Int,
    val secondaryColor: Int,
    val linkColor: Int,
    val backgroundColor: Int,
    /** Paged mode: size of the footer text and the height kept for it under the text. */
    val footerTextSize: Float,
    val footerHeight: Int,
    val paragraphAlignment: Int = -1,
) {
    companion object {
        private const val FOOTER_TEXT_SP = 12f
        private const val FOOTER_HEIGHT_DP = 24f

        fun from(
            context: Context,
            preferences: PreferencesHelper,
        ): NovelReaderStyle {
            val metrics = context.resources.displayMetrics
            val textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, preferences.novelTextSize().get().toFloat(), metrics)
            val theme = NovelReaderTheme.fromPreference(preferences.novelTheme().get())
            val background =
                when (theme) {
                    NovelReaderTheme.APP -> context.getResourceColor(android.R.attr.colorBackground)
                    NovelReaderTheme.CUSTOM -> preferences.novelCustomBackground().get()
                    else -> theme.background
                }
            val preferredTextColor =
                when (theme) {
                    NovelReaderTheme.APP -> context.getResourceColor(R.attr.colorOnBackground)
                    NovelReaderTheme.CUSTOM ->
                        preferences.novelCustomText().get().takeIf { it != 0 } ?: NovelReaderTheme.textFor(background)
                    else -> theme.text
                }
            val textColor = readableColor(preferredTextColor, background)
            val linkColor =
                if (theme == NovelReaderTheme.APP) {
                    context.getResourceColor(R.attr.colorPrimary)
                } else {
                    // Blue that reads on the page's background
                    if (NovelReaderTheme.isLight(background)) 0xFF1A5FB4.toInt() else 0xFF8AB4F8.toInt()
                }
            return NovelReaderStyle(
                textSize = textSize,
                lineHeight = preferences.novelLineHeight().get() / 10f,
                letterSpacing = preferences.novelLetterSpacing().get() / 100f,
                paragraphSpacing = (preferences.novelParagraphSpacing().get() / 10f * textSize).roundToInt(),
                paragraphIndent = (preferences.novelParagraphIndent().get() / 10f * textSize).roundToInt(),
                horizontalMargin = (preferences.novelHorizontalMargin().get() * metrics.density).roundToInt(),
                verticalMargin = (preferences.novelVerticalMargin().get() * metrics.density).roundToInt(),
                justify = preferences.novelJustify().get(),
                hyphenation = preferences.novelHyphenation().get(),
                bionic = preferences.novelBionicReading().get(),
                typeface = NovelFonts.typeface(context, preferences.novelFont().get()),
                textColor = textColor,
                secondaryColor = readableColor(ColorUtils.setAlphaComponent(textColor, 0xA0), background),
                linkColor = readableColor(linkColor, background),
                backgroundColor = background,
                footerTextSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, FOOTER_TEXT_SP, metrics),
                footerHeight =
                    maxOf(
                        FOOTER_HEIGHT_DP * metrics.density,
                        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f, metrics),
                    ).roundToInt(),
                paragraphAlignment = preferences.novelAlignment().get(),
            )
        }
    }
}

/**
 * Lays out novel text blocks with [StaticLayout]: inline styles become spans, the block's kind and alignment its
 * paragraph format. Layouts are kept in an LRU cache (by bytes) keyed by chapter, block, width and style, so scrolling back and the
 * background pass that lays out a whole chapter in advance do not repeat the work.
 */
internal class NovelTextRenderer {
    private data class Key(
        val revision: String,
        val blockIndex: Int,
        val width: Int,
        val style: NovelReaderStyle,
        val vertical: Boolean,
    )

    /** Limited by the memory the layouts hold, so long paragraphs and tables do not crowd the cache past [CACHE_BYTES]. */
    private val layouts =
        object : LruCache<Key, NovelBlockLayout>(CACHE_BYTES) {
            override fun sizeOf(
                key: Key,
                value: NovelBlockLayout,
            ) = value.estimatedBytes
        }

    /** Embedded fonts by URI; null for a file that could not be read. */
    private val fonts = mutableMapOf<String, Typeface?>()

    fun cached(
        revision: String,
        blockIndex: Int,
        width: Int,
        style: NovelReaderStyle,
        vertical: Boolean = false,
    ): NovelBlockLayout? = layouts.get(Key(revision, blockIndex, width, style, vertical))

    /** The layout of [block] in [width]; [vertical] lays it out for vertical writing, to be drawn turned 90° clockwise. */
    fun layout(
        revision: String,
        blockIndex: Int,
        block: NovelTextualBlock,
        width: Int,
        style: NovelReaderStyle,
        vertical: Boolean = false,
        resources: Map<ResourceKey, NovelResourceResult.Reference> = emptyMap(),
    ): NovelBlockLayout {
        val key = Key(revision, blockIndex, width, style, vertical)
        layouts.get(key)?.let { return it }
        val layout =
            when (block) {
                is NovelTextBlock -> NovelTextLayout(build(block, spanned(block, style, vertical, resources = resources), width, style))
                is NovelTableBlock -> buildTable(block, width, style, vertical, resources)
            }
        layouts.put(key, layout)
        return layout
    }

    fun clear() = layouts.evictAll()

    private fun paint(style: NovelReaderStyle) =
        TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG).apply {
            textSize = style.textSize
            typeface = style.typeface
            letterSpacing = style.letterSpacing
            color = style.textColor
            linkColor = style.linkColor
        }

    private fun build(
        block: NovelTextBlock,
        text: CharSequence,
        width: Int,
        style: NovelReaderStyle,
        inTable: Boolean = false,
    ): StaticLayout {
        val alignment =
            if (!inTable && block.align == NovelAlign.START && block.kind == NovelTextKind.PARAGRAPH) {
                NovelAlign.entries.getOrNull(style.paragraphAlignment) ?: if (style.justify) NovelAlign.JUSTIFY else block.align
            } else {
                block.align
            }
        val justify =
            !inTable &&
                alignment == NovelAlign.JUSTIFY
        return StaticLayout.Builder
            .obtain(
                text,
                0,
                text.length,
                paint(style).apply {
                    if (!inTable) {
                        val box = block.style.box
                        color = readableColor(box.foreground ?: style.textColor, box.background ?: style.backgroundColor)
                    }
                },
                width.coerceAtLeast(1),
            ).setAlignment(alignmentOf(alignment))
            .setLineSpacing(0f, if (block.kind == NovelTextKind.HEADING || inTable) TABLE_LINE_HEIGHT else style.lineHeight)
            .setIncludePad(false)
            .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY)
            .setHyphenationFrequency(if (style.hyphenation) Layout.HYPHENATION_FREQUENCY_NORMAL else Layout.HYPHENATION_FREQUENCY_NONE)
            .setJustificationMode(if (justify) Layout.JUSTIFICATION_MODE_INTER_WORD else Layout.JUSTIFICATION_MODE_NONE)
            .build()
    }

    private fun buildTable(
        block: NovelTableBlock,
        width: Int,
        style: NovelReaderStyle,
        vertical: Boolean,
        resources: Map<ResourceKey, NovelResourceResult.Reference>,
    ): NovelTableLayout {
        val cells =
            block.rows.map { row ->
                row.map { Triple(spanned(it.block, style, vertical, inTable = true, resources = resources), it.block.start, it.header) }
            }
        val flat = block.rows.flatten()
        return NovelTableLayout.build(
            text = block.text,
            cells = cells,
            columnCount = block.columnCount,
            width = width,
            paint = paint(style),
            padding = (style.textSize * TABLE_PADDING).roundToInt(),
            border = (style.textSize / TABLE_BORDER).coerceAtLeast(1f),
            borderColor = ColorUtils.setAlphaComponent(style.textColor, TABLE_BORDER_ALPHA),
            headerColor = ColorUtils.setAlphaComponent(style.textColor, TABLE_HEADER_ALPHA),
        ) { text, index, cellWidth -> build(flat[index].block, text, cellWidth, style, inTable = true) }
    }

    private fun font(uri: String): Typeface? =
        synchronized(fonts) {
            fonts.getOrPut(uri) {
                val path = Uri.parse(uri).path ?: return@getOrPut null
                runCatching { Typeface.createFromFile(path) }.getOrNull()
            }
        }

    private fun alignmentOf(align: NovelAlign) =
        when (align) {
            NovelAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            NovelAlign.END -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_NORMAL
        }

    fun spanned(
        block: NovelTextBlock,
        style: NovelReaderStyle,
        vertical: Boolean = false,
        inTable: Boolean = false,
        resources: Map<ResourceKey, NovelResourceResult.Reference> = emptyMap(),
    ): CharSequence {
        val text = SpannableStringBuilder(block.text)
        val all = Spanned.SPAN_INCLUSIVE_EXCLUSIVE
        when (block.kind) {
            NovelTextKind.HEADING -> {
                text.setSpan(RelativeSizeSpan(HEADING_SIZES.getOrElse(block.level - 1) { 1f }), 0, text.length, all)
                text.setSpan(StyleSpan(Typeface.BOLD), 0, text.length, all)
            }
            NovelTextKind.QUOTE -> text.setSpan(QuoteSpan(style.secondaryColor), 0, text.length, Spanned.SPAN_PARAGRAPH)
            NovelTextKind.PREFORMATTED -> {
                text.setSpan(TypefaceSpan("monospace"), 0, text.length, all)
                text.setSpan(RelativeSizeSpan(0.9f), 0, text.length, all)
            }
            NovelTextKind.PARAGRAPH ->
                if (!inTable && style.paragraphIndent > 0 && (block.align == NovelAlign.START || block.align == NovelAlign.JUSTIFY)) {
                    text.setSpan(LeadingMarginSpan.Standard(style.paragraphIndent, 0), 0, text.length, Spanned.SPAN_PARAGRAPH)
                }
        }
        block.spans.forEach { span ->
            val start = span.start.coerceIn(0, text.length)
            val end = span.end.coerceIn(start, text.length)
            if (end == start) return@forEach
            val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            when (span.style) {
                NovelStyle.BOLD -> text.setSpan(StyleSpan(Typeface.BOLD), start, end, flags)
                NovelStyle.ITALIC -> text.setSpan(StyleSpan(Typeface.ITALIC), start, end, flags)
                NovelStyle.UNDERLINE -> text.setSpan(UnderlineSpan(), start, end, flags)
                NovelStyle.STRIKE -> text.setSpan(StrikethroughSpan(), start, end, flags)
                NovelStyle.SUBSCRIPT -> {
                    text.setSpan(SubscriptSpan(), start, end, flags)
                    text.setSpan(RelativeSizeSpan(SCRIPT_SIZE), start, end, flags)
                }
                NovelStyle.SUPERSCRIPT -> {
                    text.setSpan(SuperscriptSpan(), start, end, flags)
                    text.setSpan(RelativeSizeSpan(SCRIPT_SIZE), start, end, flags)
                }
                NovelStyle.MONOSPACE -> text.setSpan(TypefaceSpan("monospace"), start, end, flags)
                NovelStyle.SMALL -> text.setSpan(RelativeSizeSpan(SMALL_SIZE), start, end, flags)
                NovelStyle.BIG -> text.setSpan(RelativeSizeSpan(BIG_SIZE), start, end, flags)
                NovelStyle.LINK -> {
                    val background = if (inTable) style.backgroundColor else block.style.box.background ?: style.backgroundColor
                    text.setSpan(ForegroundColorSpan(readableColor(style.linkColor, background)), start, end, flags)
                    text.setSpan(UnderlineSpan(), start, end, flags)
                }
                NovelStyle.RUBY -> span.value?.let { text.setSpan(NovelRubySpan(it, vertical), start, end, flags) }
                NovelStyle.FONT ->
                    (span.payload as? InlinePayload.Font)
                        ?.key
                        ?.let { resources[it]?.uri }
                        ?.let(::font)
                        ?.let { text.setSpan(NovelFontSpan(it), start, end, flags) }
                NovelStyle.FLOW -> Unit
                NovelStyle.SIZE ->
                    span.value?.toFloatOrNull()?.let { text.setSpan(RelativeSizeSpan(it.coerceIn(MIN_SIZE, MAX_SIZE)), start, end, flags) }
            }
        }
        if (vertical) {
            // Kanji, kana and fullwidth punctuation stand upright; other text stays turned, as in vertical writing
            val ruby = block.spans.filter { it.style == NovelStyle.RUBY }
            NovelVerticalText.uprightRuns(block.text).forEach { run ->
                var index = run.first
                while (index <= run.last) {
                    val next = index + Character.charCount(Character.codePointAt(block.text, index))
                    if (ruby.none { index < it.end && next > it.start }) {
                        text.setSpan(NovelUprightSpan(), index, next, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    index = next
                }
            }
        }
        if (style.bionic && (block.kind == NovelTextKind.PARAGRAPH || block.kind == NovelTextKind.QUOTE)) {
            val ranges = NovelBionic.boldRanges(block.text)
            for (index in 0 until ranges.size - 1 step 2) {
                text.setSpan(StyleSpan(Typeface.BOLD), ranges[index], ranges[index + 1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        if (block.kind == NovelTextKind.HEADING && block.align == NovelAlign.START) {
            text.setSpan(AlignmentSpan.Standard(Layout.Alignment.ALIGN_NORMAL), 0, text.length, Spanned.SPAN_PARAGRAPH)
        }
        return text
    }

    private companion object {
        const val CACHE_BYTES = 8 shl 20
        const val TABLE_LINE_HEIGHT = 1.2f
        const val TABLE_PADDING = 0.4f
        const val TABLE_BORDER = 16f
        const val TABLE_BORDER_ALPHA = 0x40
        const val TABLE_HEADER_ALPHA = 0x14
        const val MIN_SIZE = 0.5f
        const val MAX_SIZE = 2.5f
        const val SCRIPT_SIZE = 0.75f
        const val SMALL_SIZE = 0.85f
        const val BIG_SIZE = 1.2f
        val HEADING_SIZES = floatArrayOf(1.6f, 1.4f, 1.25f, 1.15f, 1.05f, 1f)
    }
}
// 8SIX <--
