package eu.kanade.tachiyomi.ui.reader.novel

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Choreographer
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.doOnLayout
import androidx.core.view.doOnPreDraw
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.preference.asImmediateFlowIn
import eu.kanade.tachiyomi.databinding.NovelReaderActivityBinding
import eu.kanade.tachiyomi.novel.highlight.NovelHighlight
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightMarkdown
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightRepository
import eu.kanade.tachiyomi.novel.text.NovelChapterContent
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.novel.text.NovelSelection
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.novel.text.NovelTextKind
import eu.kanade.tachiyomi.novel.text.NovelTextualBlock
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import timber.log.Timber
import kotlin.math.roundToInt

// 8SIX -->

/**
 * The novel reader: chapter text drawn natively, scrolled continuously across chapters, one chapter at a time, or
 * turned as pages. The reading position is the offset of the first character on screen, so it reopens on the same
 * line with another font size, width, mode or device.
 */
class NovelReaderActivity : BaseActivity<NovelReaderActivityBinding>() {
    private val viewModel by viewModels<NovelReaderViewModel>()
    private val renderer = NovelTextRenderer()
    private lateinit var adapter: NovelReaderAdapter
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var style: NovelReaderStyle
    private val snapHelper = PagerSnapHelper()

    private var menuVisible = true
    private var currentChapterId: Long? = null
    private var restoring: Pair<Long, Int>? = null
    private var layoutJob: Job? = null
    private var firstFrameLogged = false
    private val insetsController by lazy { WindowInsetsControllerCompat(window, binding.root) }
    private var barInsets = Insets.NONE
    private var observing = false
    private var paged = false

    /** Pages of each chapter, for the current width, height and style. */
    private val pages = mutableMapOf<Long, List<NovelPaginator.Page>>()
    private val paging = mutableMapOf<Long, Job>()

    /** Rows must be bound again: the width, height or mode changed. */
    private var rebind = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = NovelReaderActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        style = NovelReaderStyle.from(this, preferences)
        binding.root.setBackgroundColor(style.backgroundColor)
        adapter =
            NovelReaderAdapter(
                renderer,
                object : NovelReaderAdapter.Listener {
                    override fun onRetry(chapterId: Long) = viewModel.retry(chapterId)

                    override fun onOpenChapter(chapter: Chapter) = viewModel.open(chapter)

                    override fun onImageClick(url: String) = openInBrowser(url)
                },
            ).also { it.style = style }
        layoutManager = LinearLayoutManager(this)
        binding.recycler.layoutManager = layoutManager
        binding.recycler.adapter = adapter
        binding.recycler.itemAnimator = null
        binding.recycler.setItemViewCacheSize(4)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.menu.add(R.string.novel_search_chapter).apply {
            setIcon(R.drawable.ic_search_24dp)
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            setOnMenuItemClickListener {
                openSearch()
                true
            }
        }
        binding.toolbar.menu.add(R.string.novel_contents).apply {
            setIcon(R.drawable.ic_format_list_numbered_24dp)
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            setOnMenuItemClickListener {
                openContents()
                true
            }
        }
        binding.toolbar.menu.add(R.string.novel_highlights).apply {
            setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER)
            setOnMenuItemClickListener {
                openHighlights()
                true
            }
        }
        binding.toolbar.menu.add(R.string.novel_text_settings).apply {
            setIcon(R.drawable.ic_format_size_24dp)
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            setOnMenuItemClickListener {
                settingsSheet = NovelReaderSettingsSheet(this@NovelReaderActivity) { importFont.launch(arrayOf("*/*")) }.also { it.show() }
                true
            }
        }
        binding.previousChapter.setOnClickListener { currentChapterId?.let(viewModel::previousChapter)?.let(viewModel::open) }
        binding.nextChapter.setOnClickListener { currentChapterId?.let(viewModel::nextChapter)?.let(viewModel::open) }
        binding.autoScroll.setOnClickListener { if (autoScroll == null) startAutoScroll() else stopAutoScroll() }
        binding.slider.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val chapterId = currentChapterId ?: return@addOnChangeListener
            val length = contentOf(chapterId)?.length ?: return@addOnChangeListener
            scrollTo(chapterId, (value / 100f * length).roundToInt())
            binding.percent.text = "${value.roundToInt()}%"
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            // Ignoring visibility: hiding the bars must not move the text
            val bars = insets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.appBar.updatePadding(top = bars.top, left = bars.left, right = bars.right)
            binding.bottomBar.updatePadding(bottom = bars.bottom, left = bars.left + PADDING, right = bars.right + PADDING)
            if (bars != barInsets) {
                barInsets = bars
                applyMode()
            }
            insets
        }
        setupScrolling()
        setupTaps()
        applyMode()
        observePreferences()

        val mangaId = intent.getLongExtra(MANGA, -1)
        val chapterId = intent.getLongExtra(CHAPTER, -1)
        viewModel.init(mangaId, chapterId)
        binding.recycler.addOnLayoutChangeListener { view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (right - left == oldRight - oldLeft && bottom - top == oldBottom - oldTop && observing) return@addOnLayoutChangeListener
            view.post { onSizeChanged() }
        }
        // Reading starts full screen, as in the manga reader; a tap shows the bars
        binding.appBar.doOnLayout { setMenuVisible(savedInstanceState?.getBoolean(MENU_VISIBLE) ?: false, animate = false) }
    }

    /** The list's size is known or changed (rotation, split screen): lay out again at the same place. */
    private fun onSizeChanged() {
        val width = binding.recycler.width - 2 * style.horizontalMargin
        if (width <= 0) return
        if (observing && width == adapter.textWidth && pageHeight() == pagedHeight) return
        if (observing) relayout()
        adapter.textWidth = width
        if (!observing) {
            observing = true
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    viewModel.state.collect(::render)
                }
            }
        }
    }

    /** Keeps the reading position and drops the pages, before the text is laid out anew. */
    private fun relayout() {
        if (restoring == null) restoring = topPosition()
        pages.clear()
        paging.values.forEach { it.cancel() }
        paging.clear()
        rebind = true
        adapter.textWidth = binding.recycler.width - 2 * style.horizontalMargin
        if (observing) render(viewModel.state.value)
    }

    /** Sets the list up for the reading mode: vertical rows, or horizontal pages that snap. */
    private fun applyMode(force: Boolean = false) {
        val paged = viewModel.paged
        val changed = paged != this.paged
        this.paged = paged
        layoutManager.orientation = if (paged) RecyclerView.HORIZONTAL else RecyclerView.VERTICAL
        snapHelper.attachToRecyclerView(if (paged) binding.recycler else null)
        adapter.paged = paged
        adapter.pageInsetTop = barInsets.top + style.verticalMargin
        adapter.pageInsetBottom = barInsets.bottom + style.verticalMargin + style.footerHeight
        if (paged) {
            binding.recycler.updatePadding(top = 0, bottom = 0)
        } else {
            binding.recycler.updatePadding(top = barInsets.top + style.verticalMargin, bottom = barInsets.bottom + style.verticalMargin)
        }
        if (force || changed || pageHeight() != pagedHeight) {
            // A new row size needs new views
            binding.recycler.recycledViewPool.clear()
            relayout()
        }
    }

    private var pagedHeight = 0

    /**
     * The exact position last opened. While its page is on screen it stays the reading position, so paging again
     * (rotation, another size) does not drift back to the start of a page each time.
     */
    private var pinned: Pair<Long, Int>? = null

    /** The height text can fill on a page. */
    private fun pageHeight() = binding.recycler.height - adapter.pageInsetTop - adapter.pageInsetBottom

    /** The reading mode changed: reopen the chapter on screen, alone, at the same character. */
    private fun onModeChanged() {
        val position = pinned?.takeIf { paged } ?: topPosition()
        applyMode()
        val (chapterId, offset) = position ?: return
        val chapter =
            viewModel.state.value.chapters
                .find { it.id == chapterId }
                ?.chapter ?: return
        viewModel.open(chapter, offset)
    }

    /** A text setting changed: new colors and sizes, then the text is laid out again in place. */
    private fun applyStyle() {
        val style = NovelReaderStyle.from(this, preferences)
        if (style == this.style) return
        this.style = style
        adapter.style = style
        binding.root.setBackgroundColor(style.backgroundColor)
        binding.errorText.setTextColor(style.textColor)
        applyMode(force = true)
    }

    private fun observePreferences() {
        preferences
            .novelReadingMode()
            .asFlow()
            .drop(1)
            .onEach { onModeChanged() }
            .launchIn(lifecycleScope)
        merge(
            preferences.novelFont().asFlow().drop(1),
            preferences.novelTextSize().asFlow().drop(1),
            preferences.novelLineHeight().asFlow().drop(1),
            preferences.novelLetterSpacing().asFlow().drop(1),
            preferences.novelParagraphSpacing().asFlow().drop(1),
            preferences.novelParagraphIndent().asFlow().drop(1),
            preferences.novelHorizontalMargin().asFlow().drop(1),
            preferences.novelVerticalMargin().asFlow().drop(1),
            preferences.novelJustify().asFlow().drop(1),
            preferences.novelHyphenation().asFlow().drop(1),
            preferences.novelBionicReading().asFlow().drop(1),
            preferences.novelTheme().asFlow().drop(1),
            preferences.novelCustomBackground().asFlow().drop(1),
            preferences.novelCustomText().asFlow().drop(1),
        ).debounce(STYLE_DEBOUNCE_MILLIS)
            .onEach { applyStyle() }
            .launchIn(lifecycleScope)
        preferences
            .novelAutoScrollSpeed()
            .asFlow()
            .drop(1)
            .onEach { speed -> if (autoScroll != null) autoScroll = NovelAutoScroll(speed) }
            .launchIn(lifecycleScope)
        preferences
            .novelKeepScreenOn()
            .asImmediateFlowIn(lifecycleScope) { keep ->
                if (keep) {
                    window.addFlags(
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
    }

    private var settingsSheet: NovelReaderSettingsSheet? = null

    private val importFont =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri ?: return@registerForActivityResult
            lifecycleScope.launch {
                val name = UniFile.fromUri(this@NovelReaderActivity, uri)?.name ?: "font.ttf"
                val result = withContext(Dispatchers.IO) { runCatching { NovelFonts.import(this@NovelReaderActivity, uri, name) } }
                result
                    .onSuccess { choice ->
                        preferences.novelFont().set(choice)
                        toast(R.string.novel_font_imported)
                        settingsSheet?.setupFonts()
                    }.onFailure { toast(getString(R.string.novel_font_invalid, it.message.orEmpty())) }
            }
        }

    private fun render(state: NovelReaderViewModel.State) {
        binding.errorText.isVisible = state.error != null
        binding.errorText.text = state.error
        binding.progress.isVisible = state.error == null && state.chapters.all { it.content == null && it.error == null }
        if (adapter.headers == null) adapter.headers = viewModel.sourceHeaders()
        state.manga?.let { binding.toolbar.title = it.title }
        if (state.restore != null) {
            restoring = state.restore
            currentChapterId = state.restore.first
            viewModel.consumeRestore()
        }
        // Vertical writing reads from right to left: the next page is on the left
        val rightToLeft = paged && state.chapters.any { it.content?.vertical == true }
        if (layoutManager.reverseLayout != rightToLeft) layoutManager.reverseLayout = rightToLeft
        val items = itemsOf(state.chapters)
        // Only a chapter added before the current one moves the text; keep the current row in place then
        val prepended = adapter.currentList.isNotEmpty() && items.firstOrNull()?.key != adapter.currentList.firstOrNull()?.key
        val anchor = if (restoring == null && prepended) anchor() else null
        val rebind = rebind
        this.rebind = false
        adapter.submitList(items) {
            if (rebind) adapter.notifyItemRangeChanged(0, adapter.itemCount)
            val target = restoring
            if (target != null && isReady(target.first)) {
                restoring = null
                pinned = target
                scrollTo(target.first, target.second)
                binding.recycler.post { Timber.d("Novel reader: restored offset %d, top is now %s", target.second, topPosition()) }
                logFirstFrame()
            } else if (anchor != null) {
                val index = items.indexOfFirst { it.key == anchor.first }
                if (index >= 0) layoutManager.scrollToPositionWithOffset(index, anchor.second)
            }
            if (!paged) layoutAhead(state.chapters)
            state.chapters.forEach { if (it.content != null) loadHighlights(it.id) }
            // After the scroll above is laid out
            binding.recycler.post { updateProgress() }
        }
    }

    /** Whether a chapter can be shown at a position: its text is loaded and, in paged mode, paged. */
    private fun isReady(chapterId: Long): Boolean {
        val loaded =
            viewModel.state.value.chapters
                .find { it.id == chapterId } ?: return false
        if (loaded.error != null) return true
        return loaded.content != null && (!paged || pages[chapterId] != null)
    }

    /** The row at the start of the list and its distance from the start, to keep it in place when rows change before. */
    private fun anchor(): Pair<String, Int>? {
        val position = layoutManager.findFirstVisibleItemPosition()
        if (position == RecyclerView.NO_POSITION) return null
        val view = layoutManager.findViewByPosition(position) ?: return null
        return adapter.currentList
            .getOrNull(position)
            ?.key
            ?.let { it to if (paged) view.left else view.top }
    }

    private fun itemsOf(chapters: List<NovelReaderViewModel.LoadedChapter>): List<NovelReaderItem> {
        val continuous = viewModel.continuous
        return buildList {
            chapters.forEachIndexed { index, loaded ->
                val content = loaded.content
                if (!paged) add(NovelReaderItem.Header(loaded.chapter))
                when {
                    loaded.error != null -> add(NovelReaderItem.Error(loaded.id, loaded.error))
                    content == null -> add(NovelReaderItem.Loading(loaded.id))
                    paged -> {
                        val chapterPages = pages[loaded.id]
                        if (chapterPages == null) {
                            add(NovelReaderItem.Loading(loaded.id))
                            paginate(loaded.id, content)
                        } else {
                            chapterPages.forEachIndexed { pageIndex, page ->
                                add(NovelReaderItem.Page(loaded.id, loaded.chapter.name, pageIndex, chapterPages.size, page, content))
                            }
                        }
                    }
                    else ->
                        content.blocks.forEachIndexed { blockIndex, block ->
                            add(NovelReaderItem.Block(loaded.id, blockIndex, block, blockIndex == content.blocks.lastIndex))
                        }
                }
                val last = index == chapters.lastIndex
                val ready = content != null && (!paged || pages[loaded.id] != null)
                if (ready && (!continuous || (last && viewModel.nextChapter(loaded.id) == null))) {
                    add(NovelReaderItem.End(loaded.id, viewModel.nextChapter(loaded.id)))
                }
            }
        }
    }

    /** Lays out a chapter and cuts it into pages in the background, then shows them. */
    private fun paginate(
        chapterId: Long,
        content: NovelChapterContent,
    ) {
        if (paging[chapterId]?.isActive == true) return
        // Vertical writing is laid out along the page's height and paged across its width
        val vertical = content.vertical
        val width = if (vertical) pageHeight() else adapter.textWidth
        val height = if (vertical) adapter.textWidth else pageHeight()
        if (width <= 0 || height <= 0) return
        pagedHeight = pageHeight()
        if (vertical) adapter.verticalTextWidth = width
        val style = style
        paging[chapterId] =
            lifecycleScope.launch {
                val start = System.nanoTime()
                val result =
                    withContext(Dispatchers.Default) {
                        val measured =
                            content.blocks.mapIndexed { index, block ->
                                when (block) {
                                    is NovelTextualBlock -> {
                                        val layout = renderer.layout(chapterId, index, block, width, style, vertical)
                                        val heading = (block as? NovelTextBlock)?.kind == NovelTextKind.HEADING
                                        NovelPaginator.MeasuredText(
                                            block.start,
                                            IntArray(layout.lineCount + 1) { layout.lineTop(it) },
                                            IntArray(layout.lineCount + 1) { layout.lineStart(it) },
                                            if (heading) style.paragraphSpacing * 2 else style.paragraphSpacing,
                                        )
                                    }
                                    is NovelImageBlock -> NovelPaginator.MeasuredImage(block.start)
                                    is NovelRuleBlock -> NovelPaginator.MeasuredRule(block.start, style.paragraphSpacing * 3, 0)
                                }
                            }
                        NovelPaginator.paginate(measured, height)
                    }
                Timber.d(
                    "Novel reader: %d characters in %d pages in %d ms",
                    content.length,
                    result.size,
                    (System.nanoTime() - start) / 1_000_000,
                )
                pages[chapterId] = result
                render(viewModel.state.value)
            }
    }

    /** Lays out the loaded chapters' blocks in the background, so scrolling finds them ready. */
    private fun layoutAhead(chapters: List<NovelReaderViewModel.LoadedChapter>) {
        layoutJob?.cancel()
        val width = adapter.textWidth
        val style = style
        layoutJob =
            lifecycleScope.launch(Dispatchers.Default) {
                chapters.forEach { loaded ->
                    loaded.content?.blocks?.forEachIndexed { index, block ->
                        if (block is NovelTextualBlock) renderer.layout(loaded.id, index, block, width, style)
                        yield()
                    }
                }
            }
    }

    private fun contentOf(chapterId: Long) =
        viewModel.state.value.chapters
            .find { it.id == chapterId }
            ?.content

    /** Shows the line or page holding [offset] of the chapter. Offset 0 shows the chapter's start. */
    private fun scrollTo(
        chapterId: Long,
        offset: Int,
    ) {
        val items = adapter.currentList
        if (paged) {
            val chapterPages = pages[chapterId]
            val index = if (chapterPages == null) 0 else NovelPaginator.pageAt(chapterPages, offset)
            val position =
                items.indexOfFirst { it is NovelReaderItem.Page && it.chapterId == chapterId && it.index == index }.takeIf { it >= 0 }
                    ?: items.indexOfFirst { it.chapterId == chapterId }
            if (position >= 0) layoutManager.scrollToPositionWithOffset(position, 0)
            return
        }
        val content = contentOf(chapterId)
        if (content == null || offset <= 0 || content.blocks.isEmpty()) {
            val header = items.indexOfFirst { it is NovelReaderItem.Header && it.chapterId == chapterId }
            if (header >= 0) layoutManager.scrollToPositionWithOffset(header, 0)
            return
        }
        val blockIndex = content.blockIndexAt(offset)
        val position = items.indexOfFirst { it is NovelReaderItem.Block && it.chapterId == chapterId && it.index == blockIndex }
        if (position < 0) return
        val block = content.blocks[blockIndex]
        val y =
            if (block is NovelTextualBlock) {
                val layout = renderer.layout(chapterId, blockIndex, block, adapter.textWidth, style)
                layout.lineTop(layout.lineForOffset((offset - block.start).coerceIn(0, block.length)))
            } else {
                0
            }
        layoutManager.scrollToPositionWithOffset(position, -y)
    }

    /** The page on screen in paged mode. */
    private fun currentPosition(): Int {
        val view = snapHelper.findSnapView(layoutManager) ?: return layoutManager.findFirstVisibleItemPosition()
        return layoutManager.getPosition(view)
    }

    /** The chapter and character offset at the top of the reading area, or of the page on screen. */
    private fun topPosition(): Pair<Long, Int>? {
        if (paged) {
            val item = adapter.currentList.getOrNull(currentPosition()) ?: return null
            val pinned = pinned
            if (item is NovelReaderItem.Page && pinned != null && pinned.first == item.chapterId) {
                val end = pages[item.chapterId]?.getOrNull(item.index + 1)?.startOffset ?: Int.MAX_VALUE
                if (pinned.second in item.page.startOffset until end) return pinned
            }
            return item.chapterId to
                when (item) {
                    is NovelReaderItem.Page -> item.page.startOffset
                    is NovelReaderItem.End -> contentOf(item.chapterId)?.length ?: 0
                    else -> 0
                }
        }
        val top = binding.recycler.paddingTop
        val first = layoutManager.findFirstVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION) return null
        for (position in first..layoutManager.findLastVisibleItemPosition()) {
            val view = layoutManager.findViewByPosition(position) ?: continue
            if (view.bottom <= top) continue
            val item = adapter.currentList.getOrNull(position) ?: continue
            return item.chapterId to offsetIn(item, view, top - view.top)
        }
        return null
    }

    private fun offsetIn(
        item: NovelReaderItem,
        view: View,
        dy: Int,
    ): Int =
        when (item) {
            is NovelReaderItem.Block ->
                when (val block = item.block) {
                    is NovelTextualBlock -> {
                        val layout = (view as? NovelTextBlockView)?.textLayout
                        if (layout == null) block.start else block.start + layout.lineStart(layout.lineForVertical(dy.coerceAtLeast(0)))
                    }
                    is NovelImageBlock, is NovelRuleBlock -> block.start
                }
            is NovelReaderItem.End -> contentOf(item.chapterId)?.length ?: 0
            else -> 0
        }

    private fun setupScrolling() {
        binding.recycler.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int,
                ) {
                    if (restoring != null || paged) return
                    updateProgress()
                    checkFinished()
                    if (!viewModel.continuous) return
                    val remaining =
                        recyclerView.computeVerticalScrollRange() - recyclerView.computeVerticalScrollOffset() - recyclerView.height
                    if (remaining < recyclerView.height * 3 / 2) viewModel.appendNext()
                    if (dy < 0 && layoutManager.findFirstVisibleItemPosition() <= 1) viewModel.prependPrevious()
                }

                override fun onScrollStateChanged(
                    recyclerView: RecyclerView,
                    newState: Int,
                ) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) onSettled()
                }
            },
        )
    }

    /** The list stopped: save the position; in paged mode, load the chapters around and finish the chapter. */
    private fun onSettled() {
        if (restoring != null) return
        if (paged) {
            updateProgress()
            checkFinished()
            val position = currentPosition()
            if (position >= adapter.itemCount - 2) viewModel.appendNext()
            if (position <= 1) viewModel.prependPrevious()
        }
        saveProgress()
        currentChapterId?.let { if (viewModel.continuous) viewModel.trimAround(it) }
    }

    /** Updates the chapter shown in the toolbar and the progress slider; a chapter change records the one left. */
    private fun updateProgress() {
        val (chapterId, offset) = topPosition() ?: return
        val loaded =
            viewModel.state.value.chapters
                .find { it.id == chapterId } ?: return
        if (chapterId != currentChapterId) {
            viewModel.state.value.chapters
                .find { it.id == currentChapterId }
                ?.let { viewModel.saveHistory(it.chapter) }
            currentChapterId = chapterId
        }
        binding.toolbar.subtitle = loaded.chapter.name
        binding.previousChapter.isEnabled = viewModel.previousChapter(chapterId) != null
        binding.nextChapter.isEnabled = viewModel.nextChapter(chapterId) != null
        val length = loaded.content?.length ?: 0
        val percent = if (length == 0) 0 else (offset * 100f / length).roundToInt().coerceIn(0, 100)
        if (!binding.slider.isPressed) binding.slider.value = percent.toFloat()
        binding.percent.text = "$percent%"
    }

    /** A chapter whose last line or last page is on screen is finished. */
    private fun checkFinished() {
        if (paged) {
            when (val item = adapter.currentList.getOrNull(currentPosition())) {
                is NovelReaderItem.Page -> if (item.last) finish(item.chapterId)
                is NovelReaderItem.End -> finish(item.chapterId)
                else -> Unit
            }
            return
        }
        val bottom = binding.recycler.height - binding.recycler.paddingBottom
        for (position in layoutManager.findFirstVisibleItemPosition()..layoutManager.findLastVisibleItemPosition()) {
            val item = adapter.currentList.getOrNull(position) as? NovelReaderItem.Block ?: continue
            if (!item.last) continue
            val view = layoutManager.findViewByPosition(position) ?: continue
            if (view.bottom - ((view as? NovelTextBlockView)?.spaceAfter ?: 0) > bottom) continue
            finish(item.chapterId)
        }
    }

    private fun finish(chapterId: Long) {
        val loaded =
            viewModel.state.value.chapters
                .find { it.id == chapterId } ?: return
        if (!loaded.chapter.read) viewModel.saveProgress(loaded.chapter, loaded.content?.length ?: 0, finished = true)
    }

    private fun saveProgress() {
        val (chapterId, offset) = topPosition() ?: return
        val loaded =
            viewModel.state.value.chapters
                .find { it.id == chapterId } ?: return
        if (loaded.content == null) return
        Timber.d("Novel reader: saving offset %d", offset)
        viewModel.saveProgress(loaded.chapter, offset, finished = false, length = loaded.content.length)
    }

    /** Turns [delta] pages in paged mode, or scrolls most of a screen otherwise. */
    private fun turn(delta: Int) {
        if (!paged) {
            val distance = (binding.recycler.height - binding.recycler.paddingTop - binding.recycler.paddingBottom) * SCROLL_FRACTION
            binding.recycler.smoothScrollBy(0, (delta * distance).roundToInt())
            return
        }
        val target = (currentPosition() + delta).coerceIn(0, (adapter.itemCount - 1).coerceAtLeast(0))
        if (preferences.novelPageAnimation().get() && !preferences.reduceMotion().get()) {
            binding.recycler.smoothScrollToPosition(target)
        } else {
            layoutManager.scrollToPositionWithOffset(target, 0)
            binding.recycler.post { onSettled() }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val volume = event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
        if (!volume || !preferences.novelVolumeKeys().get()) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN) {
            val forward = (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) != preferences.novelVolumeKeysInverted().get()
            turn(if (forward) 1 else -1)
        }
        return true
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTaps() {
        val detector =
            GestureDetector(
                this,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onLongPress(e: MotionEvent) = startSelection(e)

                    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                        // A tap on a saved highlight opens it
                        val (chapterId, offset) = offsetAt(e) ?: (null to null)
                        val tapped = chapterId?.let { id -> highlights[id]?.lastOrNull { offset!! in it.start until it.end } }
                        if (tapped != null) {
                            editHighlight(tapped)
                            return true
                        }
                        val child = binding.recycler.findChildViewUnder(e.x, e.y)
                        val type = child?.let { binding.recycler.getChildViewHolder(it).itemViewType }
                        if (paged && (type == NovelReaderAdapter.TYPE_PAGE || type == NovelReaderAdapter.TYPE_PAGE_IMAGE)) {
                            val third = binding.recycler.width / 3f
                            val forward = if (layoutManager.reverseLayout) -1 else 1
                            when {
                                e.x < third -> turn(-forward)
                                e.x > 2 * third -> turn(forward)
                                else -> setMenuVisible(!menuVisible)
                            }
                            return true
                        }
                        if (type == null ||
                            type == NovelReaderAdapter.TYPE_TEXT ||
                            type == NovelReaderAdapter.TYPE_HEADER ||
                            type == NovelReaderAdapter.TYPE_RULE
                        ) {
                            setMenuVisible(!menuVisible)
                            return true
                        }
                        return false
                    }
                },
            )
        binding.recycler.addOnItemTouchListener(
            object : RecyclerView.SimpleOnItemTouchListener() {
                override fun onInterceptTouchEvent(
                    rv: RecyclerView,
                    e: MotionEvent,
                ): Boolean {
                    // Touching the text stops auto scroll; the tap then shows the bars as usual
                    if (e.actionMasked == MotionEvent.ACTION_DOWN) stopAutoScroll()
                    detector.onTouchEvent(e)
                    // After a long press the drag selects text instead of scrolling
                    if (selecting) onSelectionTouch(e)
                    return selecting
                }

                override fun onTouchEvent(
                    rv: RecyclerView,
                    e: MotionEvent,
                ) {
                    detector.onTouchEvent(e)
                    onSelectionTouch(e)
                }
            },
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(MENU_VISIBLE, menuVisible)
        super.onSaveInstanceState(outState)
    }

    private fun setMenuVisible(
        visible: Boolean,
        animate: Boolean = true,
    ) {
        menuVisible = visible
        val duration = if (!animate || preferences.reduceMotion().get()) 0L else ANIMATION_MILLIS
        listOf(binding.appBar to -1, binding.bottomBar to 1).forEach { (bar, direction) ->
            bar.animate().cancel()
            val hidden = direction * bar.height.toFloat()
            when {
                duration == 0L -> {
                    bar.translationY = if (visible) 0f else hidden
                    bar.isInvisible = !visible
                }
                visible -> {
                    bar.isVisible = true
                    bar
                        .animate()
                        .translationY(0f)
                        .setDuration(duration)
                        .start()
                }
                else ->
                    bar
                        .animate()
                        .translationY(hidden)
                        .setDuration(duration)
                        .withEndAction { if (!menuVisible) bar.isInvisible = true }
                        .start()
            }
        }
        if (visible) {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Highlights and notes

    private val highlightRepository by lazy { NovelHighlightRepository.get() }

    /** Saved highlights of the loaded chapters. */
    private val highlights = mutableMapOf<Long, List<NovelHighlight>>()
    private val loadingHighlights = mutableSetOf<Long>()
    private var selecting = false
    private var selectionAnchor: Pair<Int, Int>? = null

    private fun loadHighlights(
        chapterId: Long,
        force: Boolean = false,
    ) {
        if (!force && (chapterId in highlights || chapterId in loadingHighlights)) return
        loadingHighlights += chapterId
        lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) { runCatching { highlightRepository.forChapter(chapterId) }.getOrDefault(emptyList()) }
            loadingHighlights -= chapterId
            val changed = list != highlights[chapterId].orEmpty()
            highlights[chapterId] = list
            if (changed) refreshMarks()
        }
    }

    private fun refreshMarks() {
        adapter.saved = highlights.toMap()
        adapter.notifyItemRangeChanged(0, adapter.itemCount)
    }

    /** The chapter and character under a touch, or null away from the text. */
    private fun offsetAt(e: MotionEvent): Pair<Long, Int>? {
        val child = binding.recycler.findChildViewUnder(e.x, e.y) ?: return null
        val item = adapter.currentList.getOrNull(binding.recycler.getChildAdapterPosition(child)) ?: return null
        val x = e.x - child.left
        val y = e.y - child.top
        val offset =
            when (child) {
                is NovelTextBlockView -> child.offsetAt(x, y)
                is NovelPageView -> child.offsetAt(x, y)
                else -> null
            } ?: return null
        return item.chapterId to offset
    }

    /** A long press selects the word under the finger; dragging then extends the selection. */
    private fun startSelection(e: MotionEvent) {
        val (chapterId, offset) = offsetAt(e) ?: return
        val text = contentOf(chapterId)?.text ?: return
        val word = NovelSelection.trim(text, NovelSelection.wordAt(text, offset).first, NovelSelection.wordAt(text, offset).second)
        if (word.first >= word.second) return
        selecting = true
        selectionAnchor = word
        binding.recycler.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        adapter.selectionColor = ColorUtils.setAlphaComponent(style.linkColor, HIGHLIGHT_ALPHA)
        adapter.selection = NovelReaderAdapter.Highlight(chapterId, word.first, word.second)
        adapter.notifyItemRangeChanged(0, adapter.itemCount)
    }

    private fun onSelectionTouch(e: MotionEvent) {
        if (!selecting) return
        when (e.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val current = adapter.selection ?: return
                val anchor = selectionAnchor ?: return
                val (chapterId, offset) = offsetAt(e) ?: return
                // The selection stays in one chapter
                if (chapterId != current.chapterId) return
                val text = contentOf(chapterId)?.text ?: return
                val (start, end) = NovelSelection.extend(text, anchor, offset)
                if (start == current.start && end == current.end) return
                adapter.selection = current.copy(start = start, end = end)
                adapter.notifyItemRangeChanged(0, adapter.itemCount)
            }
            MotionEvent.ACTION_UP -> {
                selecting = false
                val selection = adapter.selection ?: return
                val text = contentOf(selection.chapterId)?.text ?: return clearSelection()
                val mangaId = viewModel.manga?.id ?: return clearSelection()
                editHighlight(
                    NovelHighlight(
                        mangaId = mangaId,
                        chapterId = selection.chapterId,
                        start = selection.start,
                        end = selection.end,
                        // Table cells are separated by tabs in the text
                        text = text.substring(selection.start, selection.end).replace('\t', ' '),
                    ),
                )
            }
            MotionEvent.ACTION_CANCEL -> {
                selecting = false
                clearSelection()
            }
        }
    }

    private fun clearSelection() {
        if (adapter.selection == null) return
        adapter.selection = null
        adapter.notifyItemRangeChanged(0, adapter.itemCount)
    }

    /** Opens the sheet to save a new highlight, or to recolor, annotate or delete a saved one. */
    private fun editHighlight(highlight: NovelHighlight) {
        NovelHighlightSheet(
            this,
            highlight,
            onSave = { changed ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        if (changed.id == null) highlightRepository.insert(changed) else highlightRepository.update(changed)
                    }
                    loadHighlights(changed.chapterId, force = true)
                }
            },
            onDelete =
                highlight.id?.let { id ->
                    { _: NovelHighlight ->
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) { highlightRepository.delete(id) }
                            loadHighlights(highlight.chapterId, force = true)
                        }
                        Unit
                    }
                },
            onCopy = { text ->
                val clipboard = getSystemService(ClipboardManager::class.java)
                clipboard.setPrimaryClip(ClipData.newPlainText(text, text))
                // Android 13 and later show their own confirmation
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(R.string.novel_copied)
            },
            onDismissed = ::clearSelection,
        ).show()
    }

    /** The series' highlights, in reading order. */
    private fun openHighlights() {
        val mangaId = viewModel.manga?.id ?: return
        lifecycleScope.launch {
            val entries = withContext(Dispatchers.IO) { runCatching { highlightRepository.forManga(mangaId) }.getOrDefault(emptyList()) }
            NovelHighlightsListSheet(
                this@NovelReaderActivity,
                entries,
                onOpen = ::openHighlight,
                onExport = {
                    val title = viewModel.manga?.title ?: "highlights"
                    exportHighlights.launch("$title.md")
                },
            ).show()
        }
    }

    private fun openHighlight(highlight: NovelHighlight) {
        if (contentOf(highlight.chapterId) != null) {
            showHighlighted(highlight.chapterId, highlight.start, highlight.end)
            return
        }
        val chapter = viewModel.chapterList.find { it.id == highlight.chapterId } ?: return
        viewModel.open(chapter, highlight.start)
    }

    private val exportHighlights =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
            uri ?: return@registerForActivityResult
            val manga = viewModel.manga ?: return@registerForActivityResult
            lifecycleScope.launch {
                val result =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val markdown = NovelHighlightMarkdown.export(manga.title, highlightRepository.forManga(manga.id!!))
                            contentResolver.openOutputStream(uri, "wt")!!.use { it.write(markdown.toByteArray()) }
                        }
                    }
                result
                    .onSuccess { toast(R.string.novel_highlights_exported) }
                    .onFailure { toast(it.message ?: getString(R.string.unknown_error)) }
            }
        }

    // Search, contents and auto scroll

    private var searchQuery = ""
    private var highlightJob: Job? = null

    /** Searches the chapter on screen; a result opens at its line or page, highlighted for a moment. */
    private fun openSearch() {
        val chapterId = currentChapterId ?: return
        val content = contentOf(chapterId) ?: return
        NovelSearchSheet(this, content.text, searchQuery, { searchQuery = it }) { match ->
            showHighlighted(chapterId, match.start, match.end)
        }.show()
    }

    private fun showHighlighted(
        chapterId: Long,
        start: Int,
        end: Int,
    ) {
        pinned = chapterId to start
        // The bars would cover the line found
        setMenuVisible(false)
        scrollTo(chapterId, start)
        adapter.highlightColor = ColorUtils.setAlphaComponent(style.linkColor, HIGHLIGHT_ALPHA)
        adapter.highlight = NovelReaderAdapter.Highlight(chapterId, start, end)
        adapter.notifyItemRangeChanged(0, adapter.itemCount)
        binding.recycler.post {
            updateProgress()
            saveProgress()
        }
        highlightJob?.cancel()
        highlightJob =
            lifecycleScope.launch {
                delay(HIGHLIGHT_MILLIS)
                adapter.highlight = null
                adapter.notifyItemRangeChanged(0, adapter.itemCount)
            }
    }

    private fun openContents() {
        NovelContentsSheet(this, viewModel.chapterList, currentChapterId) { chapter ->
            if (chapter.id != currentChapterId) viewModel.open(chapter)
        }.show()
    }

    private var autoScroll: NovelAutoScroll? = null
    private var lastFrameNanos = 0L

    private val scrollFrame =
        object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                val scroll = autoScroll ?: return
                if (lastFrameNanos != 0L) {
                    val pixels = scroll.pixels(frameTimeNanos - lastFrameNanos, resources.displayMetrics.density)
                    if (pixels > 0) {
                        if (!binding.recycler.canScrollVertically(1)) {
                            stopAutoScroll()
                            return
                        }
                        binding.recycler.scrollBy(0, pixels)
                    }
                }
                lastFrameNanos = frameTimeNanos
                Choreographer.getInstance().postFrameCallback(this)
            }
        }

    private val pageTurn =
        object : Runnable {
            override fun run() {
                val scroll = autoScroll ?: return
                if (currentPosition() >= adapter.itemCount - 1) {
                    stopAutoScroll()
                    return
                }
                turn(1)
                binding.recycler.postDelayed(this, scroll.pageMillis)
            }
        }

    /** Scrolls on its own, or turns a page at a set pace in paged mode, until a touch or the end. */
    private fun startAutoScroll() {
        val scroll = NovelAutoScroll(preferences.novelAutoScrollSpeed().get())
        autoScroll = scroll
        setMenuVisible(false)
        updateAutoScrollButton()
        if (paged) {
            binding.recycler.postDelayed(pageTurn, scroll.pageMillis)
        } else {
            lastFrameNanos = 0L
            Choreographer.getInstance().postFrameCallback(scrollFrame)
        }
    }

    private fun stopAutoScroll() {
        if (autoScroll == null) return
        autoScroll = null
        Choreographer.getInstance().removeFrameCallback(scrollFrame)
        binding.recycler.removeCallbacks(pageTurn)
        updateAutoScrollButton()
        onSettled()
    }

    private fun updateAutoScrollButton() {
        val running = autoScroll != null
        binding.autoScroll.setIconResource(if (running) R.drawable.ic_pause_24dp else R.drawable.ic_auto_scroll_24dp)
        val label = getString(if (running) R.string.novel_auto_scroll_stop else R.string.novel_auto_scroll)
        binding.autoScroll.contentDescription = label
        binding.autoScroll.tooltipText = label
    }

    private fun logFirstFrame() {
        if (firstFrameLogged) return
        firstFrameLogged = true
        val start = System.nanoTime()
        binding.recycler.doOnPreDraw {
            Timber.i(
                "Novel reader: first chapter frame laid out in %d ms after its text was parsed",
                (System.nanoTime() - start) / 1_000_000,
            )
        }
    }

    override fun onPause() {
        stopAutoScroll()
        saveProgress()
        currentChapterId
            ?.let { id ->
                viewModel.state.value.chapters
                    .find { it.id == id }
            }?.let { viewModel.saveHistory(it.chapter) }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.resumeTimer()
        if (!menuVisible) insetsController.hide(WindowInsetsCompat.Type.systemBars())
    }

    companion object {
        private const val MANGA = "manga"
        private const val CHAPTER = "chapter"
        private const val MENU_VISIBLE = "menu_visible"
        private const val PADDING = 4
        private const val ANIMATION_MILLIS = 200L
        private const val SCROLL_FRACTION = 0.85f
        private const val STYLE_DEBOUNCE_MILLIS = 60L
        private const val HIGHLIGHT_MILLIS = 2500L
        private const val HIGHLIGHT_ALPHA = 0x66

        fun newIntent(
            context: Context,
            manga: Manga,
            chapter: Chapter,
        ): Intent {
            MainActivity.chapterIdToExitTo = 0L
            return Intent(context, NovelReaderActivity::class.java).apply {
                putExtra(MANGA, manga.id)
                putExtra(CHAPTER, chapter.id)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }
    }
}
// 8SIX <--
