package eu.kanade.tachiyomi.ui.reader.novel

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.platform.app.InstrumentationRegistry
import eu.kanade.tachiyomi.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.novel.text.NovelTextualBlock
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Captures the current renderer baseline. Strict geometry is opt-in until the CSS profile is implemented. */
class NovelFidelityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val assets = instrumentation.context.assets
    private val density = context.resources.displayMetrics.density
    private val configurationScale = context.resources.configuration.fontScale
    private val reportDirectory = File(context.cacheDir, "novel-fidelity")
    private val ids =
        listOf("title", "opener", "code", "ruby", "table", "image", "end", "hidden", "panel", "panel-text", "summary", "detail")

    @Test
    fun genesisStyles() = compareReaderWithWebView("genesis")

    @Test
    fun novelUpdatesStyles() = compareReaderWithWebView("novelupdates")

    @SuppressLint("SetJavaScriptEnabled")
    private fun compareReaderWithWebView(sheet: String) {
        reportDirectory.mkdirs()
        val font = File(reportDirectory, "DejaVuSans.ttf")
        assets.open("$ASSETS/${font.name}").use { input -> font.outputStream().use { input.copyTo(it) } }
        val nativeCss = assets.open("$ASSETS/case.css").bufferedReader().use { it.readText() }
        val authorCss = assets.open("$ASSETS/$sheet.css").bufferedReader().use { it.readText() }
        val panelClass = if (sheet == "genesis") "blue-box" else "litrpg-box litrpg-frame"
        val panelTextClass = if (sheet == "genesis") "blue-text" else "litrpg-body"
        val fixture =
            assets
                .open("$ASSETS/case.html")
                .bufferedReader()
                .use { it.readText() }
                .replace("PANEL_CLASS", panelClass)
                .replace("PANEL_TEXT_CLASS", panelTextClass)
        val clean =
            Jsoup
                .parseBodyFragment(fixture)
                .apply {
                    select("script, iframe, object, embed, link, base").remove()
                    select("[onclick], [onerror], [onload]").forEach { it.removeAttr("onclick").removeAttr("onerror").removeAttr("onload") }
                    getElementById("image")!!.attr("src", dataUri("image/png", "figure.png"))
                }.body()
                .html()
        val fontUri = dataUri("font/ttf", font.name)
        val width = (WIDTH * density).roundToInt()
        val height = (HEIGHT * density).roundToInt()
        val style = style(font)
        val reference =
            """
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <style>@font-face { font-family: fixture; src: url('$fontUri'); }
            body { font-size: ${style.textSize / density}px; } $nativeCss $authorCss</style></head>
            <body><main id="chapter">$clean</main></body></html>
            """.trimIndent()

        val finished = CountDownLatch(1)
        lateinit var web: WebView
        instrumentation.runOnMainSync {
            web =
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.blockNetworkLoads = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webViewClient =
                        object : WebViewClient() {
                            override fun onPageFinished(
                                view: WebView,
                                url: String,
                            ) {
                                finished.countDown()
                            }
                        }
                    measure(exact(width), exact(height))
                    layout(0, 0, width, height)
                    loadDataWithBaseURL("https://fixture.invalid/", reference, "text/html", "UTF-8", null)
                }
        }

        try {
            assertTrue(finished.await(10, TimeUnit.SECONDS))
            val settled = "(document.fonts.status === 'loaded' && Array.from(document.images).every(i => i.complete && i.naturalWidth > 0))"
            var ready = false
            repeat(40) {
                if (!ready) ready = evaluate(web, settled) == "true"
            }
            assertTrue("The fixture font and image must finish loading", ready)
            val native = measureNative(clean, width, height, style, sheet)
            val scroll = webBoxes(web, paged = false)
            captureWeb(web, width, height, "$sheet-web-scroll.png")
            evaluate(web, "document.querySelector('main').style.cssText = 'height:${HEIGHT}px;columns:${WIDTH}px auto;column-gap:0'")
            val pages = webBoxes(web, paged = true)
            captureWeb(web, width, height, "$sheet-web-paged.png")
            compare(sheet, "scroll", scroll, native.first)
            compare(sheet, "paged", pages, native.second)
        } finally {
            instrumentation.runOnMainSync { web.destroy() }
        }
    }

    private data class Box(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
    ) {
        fun json() = JSONArray(listOf(x, y, width, height))
    }

    private fun webBoxes(
        web: WebView,
        paged: Boolean,
    ): Map<String, List<Box>> {
        val rects = if (paged) "Array.from(e.getClientRects())" else "[e.getBoundingClientRect()]"
        val json =
            JSONArray(
                evaluate(
                    web,
                    """
                    Array.from(document.querySelectorAll('[id]')).filter(e => e.id !== 'chapter').map(e => [
                      e.id, getComputedStyle(e).display === 'none' ? [] :
                      $rects.map(r => [r.x, r.y, r.width, r.height])
                    ])
                    """.trimIndent(),
                ),
            )
        return (0 until json.length()).associate { index ->
            val item = json.getJSONArray(index)
            val boxes = item.getJSONArray(1)
            item.getString(0) to
                (0 until boxes.length()).map { part ->
                    val r = boxes.getJSONArray(part)
                    Box(r.getDouble(0).toFloat(), r.getDouble(1).toFloat(), r.getDouble(2).toFloat(), r.getDouble(3).toFloat())
                }
        }
    }

    private fun measureNative(
        html: String,
        width: Int,
        height: Int,
        style: NovelReaderStyle,
        sheet: String,
    ): Pair<Map<String, List<Box>>, Map<String, List<Box>>> {
        val chapter = NovelChapterParser.parse(html)
        val renderer = NovelTextRenderer()
        val layouts =
            chapter.blocks.mapIndexed { index, block ->
                (block as? NovelTextualBlock)?.let { renderer.layout(chapter.revision, index, it, width, style) }
            }
        val blockIds = chapter.anchors.entries.associate { (id, offset) -> chapter.blockIndexAt(offset) to id }
        val heights =
            chapter.blocks.mapIndexed { index, block ->
                layouts[index]?.height ?: when (block) {
                    is NovelImageBlock -> ((block.style.box.height ?: 48) * density).roundToInt()
                    else -> (style.paragraphSpacing * 3).coerceAtLeast(1)
                }
            }
        val scroll = linkedMapOf<String, List<Box>>()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val figure = assets.open("$ASSETS/figure.png").use { android.graphics.BitmapFactory.decodeStream(it) }
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        var top = 0
        chapter.blocks.forEachIndexed { index, block ->
            val image = block as? NovelImageBlock
            val actualWidth =
                image
                    ?.style
                    ?.box
                    ?.width
                    ?.toFloat() ?: WIDTH.toFloat()
            blockIds[index]?.let { scroll[it] = listOf(Box(0f, top / density, actualWidth, heights[index] / density)) }
            canvas.save()
            canvas.translate(0f, top.toFloat())
            if (image != null) {
                canvas.drawBitmap(figure, null, android.graphics.RectF(0f, 0f, actualWidth * density, heights[index].toFloat()), null)
            } else {
                layouts[index]?.draw(canvas)
            }
            canvas.restore()
            top += heights[index] + style.paragraphSpacing
        }
        writeBitmap(bitmap, "$sheet-native-scroll.png")

        val measured =
            chapter.blocks.mapIndexed { index, block ->
                when (block) {
                    is NovelTextualBlock -> {
                        val layout = layouts[index]!!
                        NovelPaginator.MeasuredText(
                            block.start,
                            IntArray(layout.lineCount + 1) { layout.lineTop(it) },
                            IntArray(layout.lineCount + 1) { layout.lineStart(it) },
                            style.paragraphSpacing,
                        )
                    }
                    is NovelImageBlock -> NovelPaginator.MeasuredImage(block.start)
                    is NovelRuleBlock -> NovelPaginator.MeasuredRule(block.start, heights[index], 0)
                }
            }
        val paged = linkedMapOf<String, MutableList<Box>>()
        val firstPage = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pageCanvas = Canvas(firstPage)
        pageCanvas.drawColor(Color.WHITE)
        NovelPaginator.paginate(measured, height).forEachIndexed { index, page ->
            val left = index * WIDTH.toFloat()
            page.image?.let { block ->
                blockIds[block]?.let { paged.getOrPut(it, ::mutableListOf).add(Box(left, 0f, WIDTH.toFloat(), HEIGHT.toFloat())) }
            }
            for (slice in page.slices) {
                val id = blockIds[slice.blockIndex] ?: continue
                val sliceHeight =
                    when (slice) {
                        is NovelPaginator.TextSlice ->
                            layouts[slice.blockIndex]!!.let {
                                it.lineTop(
                                    slice.endLine,
                                ) - it.lineTop(slice.firstLine)
                            }
                        is NovelPaginator.RuleSlice -> slice.height
                    }
                paged.getOrPut(id, ::mutableListOf).add(Box(left, slice.y / density, WIDTH.toFloat(), sliceHeight / density))
                if (index == 0 && slice is NovelPaginator.TextSlice) {
                    val layout = layouts[slice.blockIndex]!!
                    pageCanvas.save()
                    pageCanvas.clipRect(0, slice.y, width, slice.y + sliceHeight)
                    pageCanvas.translate(0f, (slice.y - layout.lineTop(slice.firstLine)).toFloat())
                    layout.draw(pageCanvas)
                    pageCanvas.restore()
                }
            }
        }
        writeBitmap(firstPage, "$sheet-native-paged.png")
        figure.recycle()
        return scroll to paged
    }

    private fun compare(
        sheet: String,
        mode: String,
        web: Map<String, List<Box>>,
        native: Map<String, List<Box>>,
    ) {
        val report =
            JSONObject()
                .put("stylesheet", sheet)
                .put("mode", mode)
                .put("android", android.os.Build.VERSION.RELEASE)
                .put("webView", WebView.getCurrentWebViewPackage()?.versionName)
                .put("font", "DejaVu Sans")
                .put("density", density)
                .put("fontScale", configurationScale)
                .put("width", WIDTH)
                .put("height", HEIGHT)
        val missing = (web.keys + native.keys).filter { web[it].orEmpty().isEmpty() != native[it].orEmpty().isEmpty() }
        val deviations = JSONArray()
        for (id in web.keys + native.keys) {
            val expected = web[id].orEmpty()
            val actual = native[id].orEmpty()
            if (expected.size != actual.size || expected.zip(actual).any { (a, b) -> !a.closeTo(b) }) {
                deviations.put(
                    JSONObject()
                        .put("id", id)
                        .put("web", JSONArray(expected.map(Box::json)))
                        .put("native", JSONArray(actual.map(Box::json))),
                )
            }
        }
        report.put("differences", deviations)
        val file = File(reportDirectory, "$sheet-$mode.json")
        file.writeText(report.toString(2))
        instrumentation.sendStatus(0, Bundle().apply { putString("novelFidelityReport", file.absolutePath) })
        assertEquals(ids.toSet(), web.keys)
        // The current reader has no box for a wrapping panel. Record that baseline gap.
        assertTrue("Missing or extra geometry for $missing", missing.all { it == "panel" })
        assertTrue(web["hidden"].orEmpty().isEmpty() && native["hidden"].orEmpty().isEmpty())
        val strict = InstrumentationRegistry.getArguments().getString("novelFidelityStrict") == "true"
        if (strict) assertEquals(file.absolutePath, 0, deviations.length())
    }

    private fun Box.closeTo(actual: Box): Boolean {
        val dx = max(2f, width * 0.01f)
        val dy = max(2f, height * 0.01f)
        return abs(x - actual.x) <= dx &&
            abs(y - actual.y) <= dy &&
            abs(width - actual.width) <= dx &&
            abs(height - actual.height) <= dy
    }

    private fun style(font: File) =
        NovelReaderStyle(
            textSize = 16f * density * configurationScale,
            lineHeight = 1.2f,
            letterSpacing = 0f,
            paragraphSpacing = (8 * density).roundToInt(),
            paragraphIndent = 0,
            horizontalMargin = 0,
            verticalMargin = 0,
            justify = false,
            hyphenation = false,
            bionic = false,
            typeface = Typeface.createFromFile(font),
            textColor = Color.BLACK,
            secondaryColor = Color.DKGRAY,
            linkColor = Color.BLUE,
            backgroundColor = Color.WHITE,
            footerTextSize = 0f,
            footerHeight = 0,
        )

    private fun evaluate(
        web: WebView,
        js: String,
    ): String {
        val done = CountDownLatch(1)
        var result = ""
        instrumentation.runOnMainSync {
            web.evaluateJavascript(js) {
                result = it
                done.countDown()
            }
        }
        assertTrue(done.await(10, TimeUnit.SECONDS))
        return result
    }

    private fun dataUri(
        type: String,
        name: String,
    ): String {
        val bytes = assets.open("$ASSETS/$name").use { it.readBytes() }
        return "data:$type;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
    }

    private fun captureWeb(
        web: WebView,
        width: Int,
        height: Int,
        file: String,
    ) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        instrumentation.runOnMainSync { web.draw(Canvas(bitmap)) }
        writeBitmap(bitmap, file)
    }

    private fun writeBitmap(
        bitmap: Bitmap,
        name: String,
    ) {
        File(reportDirectory, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun exact(size: Int) =
        android.view.View.MeasureSpec
            .makeMeasureSpec(size, android.view.View.MeasureSpec.EXACTLY)

    private companion object {
        const val ASSETS = "novel/fidelity"
        const val WIDTH = 360
        const val HEIGHT = 240
    }
}
