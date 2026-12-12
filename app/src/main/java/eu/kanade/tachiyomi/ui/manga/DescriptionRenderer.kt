package eu.kanade.tachiyomi.ui.manga

import android.content.Context
import android.text.SpannableStringBuilder
import android.util.LruCache
import eu.kanade.tachiyomi.util.lang.emphasisAcrossParagraphs
import io.noties.markwon.Markwon
import io.noties.markwon.SoftBreakAddsNewLinePlugin
import io.noties.markwon.image.coil.CoilImagesPlugin
import io.noties.markwon.linkify.LinkifyPlugin

// 8SIX -->

/**
 * Renders manga descriptions from markdown once: one Markwon for the app (building one ran its plugins' setup on
 * every bind) and the result kept per description, so reopening a manga or expanding its description shows it at
 * once. [prerender] does the work off the main thread as soon as a manga page starts opening.
 */
object DescriptionRenderer {
    private val cache = LruCache<String, CharSequence>(64)

    @Volatile private var markwon: Markwon? = null

    @Volatile private var markwonWithImages: Markwon? = null

    private fun markwon(
        context: Context,
        renderImages: Boolean,
    ): Markwon {
        val app = context.applicationContext
        return if (renderImages) {
            markwonWithImages ?: build(app, true).also { markwonWithImages = it }
        } else {
            markwon ?: build(app, false).also { markwon = it }
        }
    }

    private fun build(
        context: Context,
        renderImages: Boolean,
    ): Markwon =
        Markwon
            .builder(context)
            .usePlugin(LinkifyPlugin.create())
            .usePlugin(SoftBreakAddsNewLinePlugin.create())
            .apply { if (renderImages) usePlugin(CoilImagesPlugin.create(context)) }
            .build()

    private fun key(
        desc: String,
        collapsed: Boolean,
        renderImages: Boolean,
    ) = "${if (collapsed) 'c' else 'e'}${if (renderImages) 'i' else 'n'}${desc.length}:${desc.hashCode()}"

    /**
     * The description as shown: rendered from markdown, or for the [collapsed] view flattened to run on in a few lines
     * (line breaks become spaces, images and indents left out). Images aren't cached: their spans load into one view.
     */
    fun render(
        context: Context,
        desc: String,
        collapsed: Boolean,
        renderImages: Boolean,
    ): CharSequence {
        val key = key(desc, collapsed, renderImages)
        cache.get(key)?.let { return it }
        val markdown = markwon(context, renderImages).toMarkdown(desc.trim().emphasisAcrossParagraphs())
        val result = if (collapsed) flatten(markdown) else markdown
        if (!renderImages || collapsed) cache.put(key, result)
        return result
    }

    /** Renders both views of [desc] ahead of time; safe on any thread. */
    fun prerender(
        context: Context,
        desc: String?,
        renderImages: Boolean,
    ) {
        if (desc.isNullOrBlank()) return
        runCatching {
            render(context, desc, collapsed = true, renderImages)
            if (!renderImages) render(context, desc, collapsed = false, renderImages = false)
        }
    }

    private fun flatten(markdown: CharSequence): CharSequence {
        val text = SpannableStringBuilder(markdown)
        text
            .getSpans(0, text.length, android.text.style.ReplacementSpan::class.java)
            .sortedByDescending { text.getSpanStart(it) }
            .forEach { span ->
                val start = text.getSpanStart(span)
                val end = text.getSpanEnd(span)
                text.removeSpan(span)
                if (start in 0..<end) text.delete(start, end)
            }
        text.getSpans(0, text.length, android.text.style.LeadingMarginSpan::class.java).forEach(text::removeSpan)
        // Runs of whitespace to one space, from the end so earlier positions stay valid
        var i = text.length - 1
        while (i >= 0) {
            if (text[i].isWhitespace()) {
                var start = i
                while (start > 0 && text[start - 1].isWhitespace()) start--
                if (i > start || text[i] != ' ') text.replace(start, i + 1, " ")
                i = start - 1
            } else {
                i--
            }
        }
        return text.trim()
    }
}
// 8SIX <--
