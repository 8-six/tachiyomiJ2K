package eu.kanade.tachiyomi.ui.reader.novel

import android.content.Context
import android.graphics.Typeface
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
import androidx.core.graphics.ColorUtils
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.novel.text.NovelAlign
import eu.kanade.tachiyomi.novel.text.NovelBionic
import eu.kanade.tachiyomi.novel.text.NovelStyle
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.novel.text.NovelTextKind
import eu.kanade.tachiyomi.util.system.getResourceColor
import kotlin.math.roundToInt

// 8SIX -->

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
) {
    companion object {
        private const val FOOTER_TEXT_SP = 12f
        private const val FOOTER_HEIGHT_DP = 24f

        fun from(
            context: Context,
            preferences: PreferencesHelper,
        ): NovelReaderStyle {
            val metrics = context.resources.displayMetrics
            val textSize = preferences.novelTextSize().get() * metrics.scaledDensity
            val theme = NovelReaderTheme.fromPreference(preferences.novelTheme().get())
            val background =
                when (theme) {
                    NovelReaderTheme.APP -> context.getResourceColor(android.R.attr.colorBackground)
                    NovelReaderTheme.CUSTOM -> preferences.novelCustomBackground().get()
                    else -> theme.background
                }
            val textColor =
                when (theme) {
                    NovelReaderTheme.APP -> context.getResourceColor(R.attr.colorOnBackground)
                    NovelReaderTheme.CUSTOM ->
                        preferences.novelCustomText().get().takeIf { it != 0 } ?: NovelReaderTheme.textFor(background)
                    else -> theme.text
                }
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
                secondaryColor = ColorUtils.setAlphaComponent(textColor, 0xA0),
                linkColor = linkColor,
                backgroundColor = background,
                footerTextSize = FOOTER_TEXT_SP * metrics.scaledDensity,
                footerHeight = (FOOTER_HEIGHT_DP * metrics.density).roundToInt(),
            )
        }
    }
}

/**
 * Lays out novel text blocks with [StaticLayout]: inline styles become spans, the block's kind and alignment its
 * paragraph format. Layouts are kept in an LRU cache by chapter, block, width and style, so scrolling back and the
 * background pass that lays out a whole chapter in advance do not repeat the work.
 */
class NovelTextRenderer {
    private data class Key(
        val chapterId: Long,
        val blockIndex: Int,
        val width: Int,
        val style: NovelReaderStyle,
    )

    private val layouts = LruCache<Key, StaticLayout>(CACHE_SIZE)

    fun cached(
        chapterId: Long,
        blockIndex: Int,
        width: Int,
        style: NovelReaderStyle,
    ): StaticLayout? = layouts.get(Key(chapterId, blockIndex, width, style))

    fun layout(
        chapterId: Long,
        blockIndex: Int,
        block: NovelTextBlock,
        width: Int,
        style: NovelReaderStyle,
    ): StaticLayout {
        val key = Key(chapterId, blockIndex, width, style)
        layouts.get(key)?.let { return it }
        return build(block, width, style).also { layouts.put(key, it) }
    }

    fun clear() = layouts.evictAll()

    private fun build(
        block: NovelTextBlock,
        width: Int,
        style: NovelReaderStyle,
    ): StaticLayout {
        val paint =
            TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG).apply {
                textSize = style.textSize
                typeface = style.typeface
                letterSpacing = style.letterSpacing
                color = style.textColor
                linkColor = style.linkColor
            }
        val text = spanned(block, style)
        val justify =
            block.align == NovelAlign.JUSTIFY || (style.justify && block.align == NovelAlign.START && block.kind == NovelTextKind.PARAGRAPH)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(alignmentOf(block.align))
            .setLineSpacing(0f, if (block.kind == NovelTextKind.HEADING) 1.2f else style.lineHeight)
            .setIncludePad(false)
            .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY)
            .setHyphenationFrequency(if (style.hyphenation) Layout.HYPHENATION_FREQUENCY_NORMAL else Layout.HYPHENATION_FREQUENCY_NONE)
            .setJustificationMode(if (justify) Layout.JUSTIFICATION_MODE_INTER_WORD else Layout.JUSTIFICATION_MODE_NONE)
            .build()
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
                if (style.paragraphIndent > 0 && (block.align == NovelAlign.START || block.align == NovelAlign.JUSTIFY)) {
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
                NovelStyle.LINK -> text.setSpan(ForegroundColorSpan(style.linkColor), start, end, flags)
                // Ruby annotations get their own layout with vertical writing (plan phase 12)
                NovelStyle.RUBY -> Unit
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
        const val CACHE_SIZE = 600
        const val SCRIPT_SIZE = 0.75f
        const val SMALL_SIZE = 0.85f
        const val BIG_SIZE = 1.2f
        val HEADING_SIZES = floatArrayOf(1.6f, 1.4f, 1.25f, 1.15f, 1.05f, 1f)
    }
}
// 8SIX <--
