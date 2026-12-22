package eu.kanade.tachiyomi.ui.reader.novel

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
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
import android.widget.ImageView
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
import coil.load
import com.github.chrisbanes.photoview.PhotoView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.preference.asImmediateFlowIn
import eu.kanade.tachiyomi.databinding.NovelReaderActivityBinding
import eu.kanade.tachiyomi.novel.document.LinkTarget
import eu.kanade.tachiyomi.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.novel.document.NovelResourceResult
import eu.kanade.tachiyomi.novel.highlight.NovelHighlight
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightMarkdown
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightRepository
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.novel.text.NovelSelection
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.novel.text.NovelTextKind
import eu.kanade.tachiyomi.novel.text.NovelTextualBlock
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.main.SearchActivity
import eu.kanade.tachiyomi.ui.reader.novel.NovelReaderViewModel.Restore
import eu.kanade.tachiyomi.ui.webview.WebViewActivity
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.view.popupMenu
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
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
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
    private var restoring: Restore? = null
    private var activeRestore: Restore? = null
    private var renderGeneration = 0
    private var displayedDocuments = emptyMap<Long, NovelChapterDocument>()
    private var lastShown: ShownPosition? = null
    private var seeking = false
    private var seekChapterId: Long? = null
    private var pageAdvance = false
    private var layoutJob: Job? = null
    private var firstFrameLogged = false
    private val insetsController by lazy { WindowInsetsControllerCompat(window, binding.root) }
    private var barInsets = Insets.NONE
    private var observing = false
    private var paged = false

    /** Pages of each chapter, for the current width, height and style. */
    private val pages = mutableMapOf<Long, List<NovelPaginator.Page>>()
    private val paging = mutableMapOf<Long, Job>()
    private val pageRevisions = mutableMapOf<Long, String>()
    private lateinit var reloadMenuItem: MenuItem
    private lateinit var bookmarkMenuItem: MenuItem
    private var bookmarkJob: Job? = null

    private data class ShownPosition(
        val chapter: Chapter,
        val document: NovelChapterDocument,
        val offset: Int,
        val end: Boolean,
        val short: Boolean,
    ) {
        val id: Long get() = chapter.id!!
    }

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
                    override fun onRetry(chapterId: Long) = viewModel.reload(chapterId)

                    override fun onRecover(chapterId: Long) = openChapterInWebView(chapterId, recover = true)

                    override fun onOpenChapter(chapter: Chapter) = openChapter(chapter, forward = true)

                    override fun onImageClick(
                        resource: NovelResourceResult.Reference,
                        alt: String?,
                    ) = openImage(resource, alt)

                    override fun onPassageAction(
                        action: Int,
                        chapterId: Long,
                        start: Int,
                        end: Int,
                    ) {
                        val document = contentOf(chapterId) ?: return
                        if (start < 0 || end > document.length || start >= end) return
                        val passage = document.text.substring(start, end)
                        when (action) {
                            NovelAccessibleTextView.HIGHLIGHT -> {
                                val id = viewModel.manga?.id ?: return
                                val existing = highlights[chapterId]?.lastOrNull { it.start < end && it.end > start }
                                editHighlight(
                                    existing
                                        ?: NovelHighlight(mangaId = id, chapterId = chapterId, start = start, end = end, text = passage),
                                )
                            }
                            NovelAccessibleTextView.LINKS -> {
                                val links = document.linksIn(start, end).distinct()
                                if (links.isEmpty()) return
                                MaterialAlertDialogBuilder(this@NovelReaderActivity)
                                    .setTitle(R.string.novel_passage_links)
                                    .setItems(
                                        links.map { it.first }.toTypedArray(),
                                    ) { _, index -> openLink(chapterId, links[index].second) }
                                    .setNegativeButton(R.string.cancel, null)
                                    .show()
                            }
                            NovelAccessibleTextView.COPY -> copyPassage(passage)
                            NovelAccessibleTextView.CONTROLS -> setMenuVisible(true)
                        }
                    }
                },
            ).also { it.style = style }
        layoutManager = LinearLayoutManager(this)
        binding.recycler.layoutManager = layoutManager
        binding.recycler.adapter = adapter
        binding.recycler.isSaveEnabled = false
        binding.recycler.itemAnimator = null
        binding.recycler.setItemViewCacheSize(4)

        // Opaque bars: the manga reader's translucency only works over pictures, text would show through.
        // The chapter bar sits inside the bottom bar, one tone up, so no text shows between the two
        binding.appBar.setBackgroundColor(getResourceColor(R.attr.colorSurfaceContainerLow))
        binding.chapterNav.backgroundTintList = ColorStateList.valueOf(getResourceColor(R.attr.colorSurfaceContainerHighest))
        binding.toolbar.navigationIcon?.setTint(getResourceColor(R.attr.actionBarTintColor))
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.setOnClickListener {
            viewModel.manga?.id?.let { startActivity(SearchActivity.openMangaIntent(this, it)) }
        }
        binding.toolbar.menu.add(R.string.novel_search_chapter).apply {
            setIcon(R.drawable.ic_search_24dp)
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            setOnMenuItemClickListener {
                openSearch()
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
        reloadMenuItem =
            binding.toolbar.menu.add(R.string.novel_reload_chapter).apply {
                setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER)
                setOnMenuItemClickListener {
                    saveProgress()
                    currentChapterId?.let(viewModel::reload)
                    true
                }
            }
        bookmarkMenuItem =
            binding.toolbar.menu.add(R.string.bookmark_chapter).apply {
                setOnMenuItemClickListener {
                    val id = currentChapterId
                    if (id != null && bookmarkJob?.isActive != true) {
                        bookmarkJob =
                            lifecycleScope.launch {
                                try {
                                    viewModel.toggleBookmark(id)
                                    updateBookmarkMenu()
                                } catch (error: kotlinx.coroutines.CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    Snackbar.make(binding.root, R.string.novel_bookmark_failed, Snackbar.LENGTH_LONG).show()
                                }
                            }
                    }
                    true
                }
            }
        binding.toolbar.menu.add(R.string.novel_chapter_start).setOnMenuItemClickListener {
            currentChapterId?.let { id ->
                setMenuVisible(false)
                seekTo(id, 0)
            }
            true
        }
        binding.chaptersButton.setOnClickListener { openContents() }
        binding.webviewButton.setOnClickListener { openChapterInWebView() }
        binding.readingMode.setOnClickListener { button ->
            val modes =
                listOf(NovelReaderViewModel.MODE_DEFAULT to R.string.default_reading_mode) + READING_MODES.map { it.first to it.second }
            button.popupMenu(items = modes, selectedItemId = viewModel.selectedMode) {
                viewModel.setReadingMode(itemId)
            }
        }
        binding.displayOptions.setOnClickListener {
            settingsSheet =
                NovelReaderSettingsSheet(this, viewModel.selectedMode, viewModel::setReadingMode) {
                    importFont.launch(arrayOf("*/*"))
                }.also { it.show() }
        }
        binding.previousChapter.setOnClickListener {
            currentChapterId?.let(viewModel::previousChapter)?.let { openChapter(it) }
        }
        binding.nextChapter.setOnClickListener {
            currentChapterId?.let(viewModel::nextChapter)?.let { openChapter(it, forward = true) }
        }
        binding.autoScroll.setOnClickListener { if (autoScroll == null) startAutoScroll() else stopAutoScroll() }
        binding.slider.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val chapterId = currentChapterId ?: return@addOnChangeListener
            val length = contentOf(chapterId)?.length ?: return@addOnChangeListener
            seekTo(chapterId, (value / 100f * length).roundToInt())
            binding.percent.text = "${value.roundToInt()}%"
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            // Ignoring visibility: hiding the bars must not move the text
            val bars = insets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.appBar.updatePadding(top = bars.top, left = bars.left, right = bars.right)
            binding.bottomBar.updatePadding(left = bars.left, right = bars.right)
            binding.readerActions.updatePadding(bottom = bars.bottom)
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
        val saved =
            savedInstanceState?.getString(READER_POSITION)?.let { value ->
                runCatching { Json.decodeFromString<Restore>(value) }.getOrNull()
            }
        restoring = saved
        viewModel.init(mangaId, chapterId, saved)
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
        if (restoring == null) restoring = sessionPosition()
        pages.clear()
        pageRevisions.clear()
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
        if (restoring == null && (force || changed)) restoring = sessionPosition()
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
        if (force || changed || paged && pageHeight() != pagedHeight) {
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

    /** Capture the visible row before changing the orientation or adapting the chapter window. */
    private fun onModeChanged() {
        val position = sessionPosition()
        saveProgress()
        stopAutoScroll()
        val chapter =
            viewModel.state.value.chapters
                .find { it.id == position?.chapterId }
                ?.chapter
        if (chapter != null && position != null) {
            restoring = position
            viewModel.open(chapter, position)
        }
        applyMode(force = true)
    }

    private fun openChapter(
        chapter: Chapter,
        forward: Boolean = false,
        position: Restore = Restore(chapter.id!!, 0),
    ) {
        saveProgress(leaving = forward, advanced = forward)
        saveHistory()
        lastShown = null
        pinned = null
        seekChapterId = null
        restoring = position
        currentChapterId = position.chapterId
        binding.recycler.stopScroll()
        viewModel.open(chapter, position)
    }

    /** A text setting changed: new colors and sizes, then the text is laid out again in place. */
    private fun applyStyle() {
        val style = NovelReaderStyle.from(this, preferences)
        if (style == this.style) return
        if (restoring == null) restoring = sessionPosition()
        this.style = style
        adapter.style = style
        binding.root.setBackgroundColor(style.backgroundColor)
        binding.errorText.setTextColor(style.textColor)
        applyMode(force = true)
    }

    private fun observePreferences() {
        viewModel.readingMode
            .onEach(::updateReadingModeButton)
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
            preferences.novelAlignment().asFlow().drop(1),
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
        val generation = ++renderGeneration
        binding.errorText.isVisible = state.error != null
        binding.errorText.text = state.error?.let(::getString)
        binding.progress.isVisible = state.error == null && state.chapters.all { it.content == null && it.error == null }
        state.manga?.let { binding.toolbar.title = it.title }
        binding.webviewButton.isVisible = viewModel.webSourceId != null
        if (state.reloadFailed) {
            Snackbar.make(binding.root, R.string.novel_reload_failed, Snackbar.LENGTH_LONG).show()
            viewModel.consumeReloadWarning()
        }
        if (state.scriptFailed) {
            Snackbar.make(binding.root, R.string.novel_plugin_script_failed, Snackbar.LENGTH_LONG).show()
            viewModel.consumeScriptWarning()
        }

        val request = state.restore
        if (request != null && request !== activeRestore) {
            activeRestore = request
            restoring = request
            currentChapterId = request.chapterId
            pageAdvance = false
        }
        val documents = state.chapters.mapNotNull { row -> row.content?.let { row.id to it } }.toMap()
        val previous = displayedDocuments
        val expired = previous.keys.filter { previous[it]?.revision != documents[it]?.revision }
        if (expired.isNotEmpty()) {
            expired.forEach { id ->
                highlights.remove(id)
                highlightRevisions.remove(id)
                loadingHighlights.remove(id)
            }
            adapter.saved = highlights.toMap()
            if (adapter.highlight?.chapterId in expired) adapter.highlight = null
            if (adapter.selection?.chapterId in expired) {
                selecting = false
                adapter.selection = null
            }
        }
        val current = currentChapterId
        if (restoring == null && current != null && previous[current]?.revision != documents[current]?.revision) {
            restoring = sessionPosition()
        }
        (pageRevisions.keys + paging.keys).toSet().forEach { id ->
            if (documents[id]?.revision == null || pageRevisions[id] != documents[id]?.revision) {
                paging.remove(id)?.cancel()
                pages.remove(id)
                pageRevisions.remove(id)
            }
        }
        reloadMenuItem.isEnabled = current != null
        updateBookmarkMenu()
        val currentRow = state.chapters.find { it.id == current }
        if (currentRow != null && (restoring != null || currentRow.error != null)) {
            updateChrome(currentRow.chapter, 0, currentRow.content?.length ?: 0)
        }
        val rightToLeft = paged && documents[restoring?.chapterId ?: current]?.vertical == true
        if (layoutManager.reverseLayout != rightToLeft) {
            if (restoring == null) restoring = sessionPosition()
            layoutManager.reverseLayout = rightToLeft
        }
        val items = itemsOf(state.chapters)
        val prepended = adapter.currentList.isNotEmpty() && items.firstOrNull()?.key != adapter.currentList.firstOrNull()?.key
        val anchor = if (restoring == null && prepended) anchor() else null
        val rebind = rebind
        adapter.submitList(items) {
            if (generation != renderGeneration) return@submitList
            displayedDocuments = documents
            if (rebind) {
                this.rebind = false
                adapter.notifyItemRangeChanged(0, adapter.itemCount)
            }
            val target = restoring
            val document = documents[target?.chapterId]
            val ready = target != null && document != null && (!paged || pages[target.chapterId] != null)
            if (ready && target != null && document != null) {
                val offset = target.resolve(document)
                pinned = if (paged) target.chapterId to offset else null
                seekChapterId = target.chapterId.takeIf { target.seek }
                scrollTo(target.chapterId, offset)
                logFirstFrame()
            } else if (target != null && items.any { it is NovelReaderItem.Error && it.chapterId == target.chapterId }) {
                val errorRow = items.indexOfFirst { it is NovelReaderItem.Error && it.chapterId == target.chapterId }
                layoutManager.scrollToPositionWithOffset(errorRow, 0)
            } else if (anchor != null) {
                val index = items.indexOfFirst { it.key == anchor.first }
                if (index >= 0) layoutManager.scrollToPositionWithOffset(index, anchor.second)
            }
            if (!paged) layoutAhead(state.chapters)
            state.chapters.forEach { if (it.content != null) loadHighlights(it.id) }
            binding.recycler.doOnPreDraw {
                if (generation != renderGeneration) return@doOnPreDraw
                if (ready && restoring === target) {
                    restoring = null
                    request?.let(viewModel::consumeRestore)
                }
                updateProgress()
                prefetch()
            }
        }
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
                    loaded.error != null ->
                        add(
                            NovelReaderItem.Error(
                                loaded.id,
                                loaded.error.messageFor(this@NovelReaderActivity),
                                loaded.error.kind,
                                viewModel.webSourceId != null,
                            ),
                        )
                    content == null -> add(NovelReaderItem.Loading(loaded.id))
                    paged -> {
                        val chapterPages = pages[loaded.id]
                        if (chapterPages == null) {
                            add(NovelReaderItem.Loading(loaded.id))
                            paginate(loaded)
                        } else {
                            chapterPages.forEachIndexed { pageIndex, page ->
                                add(
                                    NovelReaderItem.Page(
                                        loaded.id,
                                        loaded.chapter.name,
                                        pageIndex,
                                        chapterPages.size,
                                        page,
                                        content,
                                        loaded.resources,
                                    ),
                                )
                            }
                        }
                    }
                    else ->
                        content.blocks.forEachIndexed { blockIndex, block ->
                            add(
                                NovelReaderItem.Block(
                                    loaded.id,
                                    blockIndex,
                                    block,
                                    content.revision,
                                    loaded.resources,
                                    blockIndex == content.blocks.lastIndex,
                                ),
                            )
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
    private fun paginate(loaded: NovelReaderViewModel.LoadedChapter) {
        val chapterId = loaded.id
        val content = loaded.content ?: return
        if (paging[chapterId]?.isActive == true) return
        // Vertical writing is laid out along the page's height and paged across its width
        val vertical = content.vertical
        val width = if (vertical) pageHeight() else adapter.textWidth
        val height = if (vertical) adapter.textWidth else pageHeight()
        if (width <= 0 || height <= 0) return
        pagedHeight = pageHeight()
        pageRevisions[chapterId] = content.revision
        if (vertical) adapter.verticalTextWidth = width
        val style = style
        paging[chapterId] =
            lifecycleScope.launch {
                val start = System.nanoTime()
                val result =
                    withContext(Dispatchers.Default) {
                        val measured =
                            content.blocks.mapIndexed { index, block ->
                                yield()
                                when (block) {
                                    is NovelTextualBlock -> {
                                        val layout =
                                            renderer.layout(
                                                content.revision,
                                                index,
                                                block,
                                                width,
                                                style,
                                                vertical,
                                                loaded.resources,
                                            )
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
                if (pageRevisions[chapterId] != content.revision || contentOf(chapterId)?.revision != content.revision) return@launch
                paging.remove(chapterId)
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
                    val content = loaded.content ?: return@forEach
                    content.blocks.forEachIndexed { index, block ->
                        if (block is NovelTextualBlock) {
                            renderer.layout(content.revision, index, block, width, style, resources = loaded.resources)
                        }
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
                val item = items[position] as NovelReaderItem.Block
                val layout = renderer.layout(content.revision, blockIndex, block, adapter.textWidth, style, resources = item.resources)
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
                val chapterPages = pages[item.chapterId]
                if (chapterPages != null && NovelPaginator.pageAt(chapterPages, pinned.second) == item.index) return pinned
            }
            if (restoring == null) this.pinned = null
            return item.chapterId to
                when (item) {
                    is NovelReaderItem.Page -> item.page.startOffset
                    is NovelReaderItem.End -> displayedDocuments[item.chapterId]?.length ?: 0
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
            is NovelReaderItem.End -> displayedDocuments[item.chapterId]?.length ?: 0
            else -> 0
        }

    private fun sessionPosition(): Restore? {
        restoring?.let { return it }
        val (id, offset) = topPosition() ?: lastShown?.let { it.id to it.offset } ?: return null
        val document = displayedDocuments[id]
        return Restore(id, offset, document?.location(offset), seek = seekChapterId == id)
    }

    private fun setupScrolling() {
        binding.recycler.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int,
                ) {
                    if (restoring != null || seeking || paged) return
                    val userAdvanced = dy > 0 && (recyclerView.scrollState != RecyclerView.SCROLL_STATE_IDLE || autoScroll != null)
                    updateProgress(advanced = userAdvanced)
                    prefetch()
                    if (viewModel.continuous && dy < 0 && layoutManager.findFirstVisibleItemPosition() <= 1) {
                        viewModel.prependPrevious()
                    }
                }

                override fun onScrollStateChanged(
                    recyclerView: RecyclerView,
                    newState: Int,
                ) {
                    if (newState == RecyclerView.SCROLL_STATE_DRAGGING) pageAdvance = false
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) onSettled()
                }
            },
        )
    }

    private fun prefetch() {
        if (restoring != null || !viewModel.continuous) return
        val last =
            viewModel.state.value.chapters
                .lastOrNull() ?: return
        if (currentChapterId != last.id) return
        val nearEnd =
            if (paged) {
                currentPosition() >= adapter.itemCount - 2
            } else {
                val recycler = binding.recycler
                recycler.computeVerticalScrollRange() - recycler.computeVerticalScrollOffset() < recycler.height * 5 / 2
            }
        if (nearEnd) viewModel.appendNext()
    }

    private fun onSettled() {
        if (restoring != null || seeking) return
        val latest = topPosition()
        val shown = lastShown
        val advanced =
            if (paged && latest != null && shown != null) {
                pageAdvance ||
                    latest.first == shown.id &&
                    latest.second > shown.offset ||
                    viewModel.nextChapter(shown.id)?.id == latest.first
            } else {
                false
            }
        pageAdvance = false
        updateProgress(advanced)
        prefetch()
        if (paged &&
            currentPosition() <= 1 &&
            advanced.not() &&
            currentChapterId ==
            viewModel.state.value.chapters
                .firstOrNull()
                ?.id
        ) {
            viewModel.prependPrevious()
        }
        saveProgress()
        currentChapterId?.let { if (viewModel.continuous) viewModel.trimAround(it) }
    }

    /** Updates visible position, retaining the last snapshot when a neighbor is still loading or fails. */
    private fun updateProgress(advanced: Boolean = false) {
        if (restoring != null || seeking) return
        val (chapterId, offset) = topPosition() ?: return
        val loaded =
            viewModel.state.value.chapters
                .find { it.id == chapterId } ?: return
        val old = lastShown
        if (chapterId != currentChapterId) {
            if (old != null && old.id != chapterId) {
                val next = viewModel.nextChapter(old.id)?.id
                saveShown(old, leaving = advanced && next == chapterId, advanced = advanced && next == chapterId)
                saveHistory()
                lastShown = null
                if (seekChapterId == old.id) seekChapterId = null
            }
            currentChapterId = chapterId
        }
        val document = displayedDocuments[chapterId]
        if (document != null) {
            val (end, fits) = visibleEnd(chapterId)
            val short = fits || (old?.id == chapterId && old.document.revision == document.revision && old.short)
            if (!end && seekChapterId == chapterId) seekChapterId = null
            val shown = ShownPosition(loaded.chapter, document, offset, end, short)
            lastShown = shown
            if (advanced && end && !short) saveShown(shown, advanced = true)
        }
        updateChrome(loaded.chapter, offset, document?.length ?: 0)
    }

    private fun updateChrome(
        chapter: Chapter,
        offset: Int,
        length: Int,
    ) {
        binding.toolbar.subtitle = chapter.name
        updateBookmarkMenu()
        binding.previousChapter.isEnabled = viewModel.previousChapter(chapter.id!!) != null
        binding.nextChapter.isEnabled = viewModel.nextChapter(chapter.id!!) != null
        val percent = if (length == 0) 0 else (offset * 100f / length).roundToInt().coerceIn(0, 100)
        if (!binding.slider.isPressed) binding.slider.value = percent.toFloat()
        binding.percent.text = "$percent%"
    }

    /** The last line must be visible. Short chapters must also show their beginning in the same viewport. */
    private fun visibleEnd(chapterId: Long): Pair<Boolean, Boolean> {
        if (paged) {
            val item = adapter.currentList.getOrNull(currentPosition())
            if (item?.chapterId != chapterId) return false to false
            val end = item is NovelReaderItem.End || item is NovelReaderItem.Page && item.last
            return end to (end && pages[chapterId]?.size == 1)
        }
        val top = binding.recycler.paddingTop
        val bottom = binding.recycler.height - binding.recycler.paddingBottom
        var start = false
        var end = false
        for (position in layoutManager.findFirstVisibleItemPosition()..layoutManager.findLastVisibleItemPosition()) {
            val item = adapter.currentList.getOrNull(position) as? NovelReaderItem.Block ?: continue
            if (item.chapterId != chapterId) continue
            val view = layoutManager.findViewByPosition(position) ?: continue
            if (item.index == 0 && view.top >= top && view.top < bottom) start = true
            val textBottom = view.bottom - ((view as? NovelTextBlockView)?.spaceAfter ?: 0)
            if (item.last && view.top < bottom && textBottom in (top + 1)..bottom) end = true
        }
        return end to (start && end)
    }

    private fun saveShown(
        shown: ShownPosition,
        leaving: Boolean = false,
        advanced: Boolean = false,
    ) {
        val finish = NovelProgress.completes(shown.end, shown.short, advanced, leaving, seekChapterId == shown.id)
        viewModel.saveProgress(shown.chapter, shown.document, shown.offset, finish)
    }

    private fun saveProgress(
        leaving: Boolean = false,
        advanced: Boolean = false,
    ) {
        if (restoring == null && !seeking) {
            val top = topPosition()
            val last = lastShown
            if (top != null && top.first == last?.id) {
                val (end, short) = visibleEnd(last.id)
                saveShown(last.copy(offset = top.second, end = end, short = short || last.short), leaving, advanced)
                return
            }
        }
        lastShown?.let { saveShown(it, leaving, advanced) }
    }

    private fun saveHistory() {
        lastShown?.chapter?.let(viewModel::saveHistory)
    }

    private fun seekTo(
        chapterId: Long,
        offset: Int,
    ) {
        seeking = true
        seekChapterId = chapterId
        pinned = if (paged) chapterId to offset else null
        pageAdvance = false
        scrollTo(chapterId, offset)
        binding.recycler.doOnPreDraw {
            seeking = false
            updateProgress()
            saveProgress()
        }
    }

    /** Turns [delta] pages in paged mode, or scrolls most of a screen otherwise. */
    private fun turn(delta: Int) {
        if (restoring != null) return
        if (!paged) {
            if (delta > 0 && !binding.recycler.canScrollVertically(1)) saveProgress(leaving = true, advanced = true)
            val distance = (binding.recycler.height - binding.recycler.paddingTop - binding.recycler.paddingBottom) * SCROLL_FRACTION
            binding.recycler.smoothScrollBy(0, (delta * distance).roundToInt())
            return
        }
        val current = currentPosition()
        val target = (current + delta).coerceIn(0, (adapter.itemCount - 1).coerceAtLeast(0))
        if (target == current) {
            if (delta > 0) saveProgress(leaving = true, advanced = true)
            return
        }
        pinned = null
        pageAdvance = delta > 0
        if (preferences.novelPageAnimation().get() &&
            !preferences.reduceMotion().get() &&
            preferences.novelTheme().get() != NovelReaderTheme.E_INK.prefValue
        ) {
            binding.recycler.smoothScrollToPosition(target)
        } else {
            layoutManager.scrollToPositionWithOffset(target, 0)
            binding.recycler.doOnPreDraw { onSettled() }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_PAGE_DOWN || event.keyCode == KeyEvent.KEYCODE_PAGE_UP) {
            if (event.action == KeyEvent.ACTION_DOWN) turn(if (event.keyCode == KeyEvent.KEYCODE_PAGE_DOWN) 1 else -1)
            return true
        }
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
                        val link = offsetAt(e, strict = true)
                        if (link != null) {
                            val (id, character) = link
                            val target = contentOf(id)?.linkAt(character)
                            if (target != null) {
                                openLink(id, target)
                                return true
                            }
                        }
                        // A tap on a saved highlight opens it
                        val (chapterId, offset) = offsetAt(e) ?: (null to null)
                        val tapped = chapterId?.let { id -> highlights[id]?.lastOrNull { offset!! in it.start until it.end } }
                        if (tapped != null) {
                            editHighlight(tapped)
                            return true
                        }
                        val child = binding.recycler.findChildViewUnder(e.x, e.y)
                        val type = child?.let { binding.recycler.getChildViewHolder(it).itemViewType }
                        if (type == NovelReaderAdapter.TYPE_PAGE_IMAGE && child is ImageView) {
                            val image = child.drawable
                            if (image != null) {
                                val bounds = RectF(image.bounds)
                                child.imageMatrix.mapRect(bounds)
                                if (bounds.contains(e.x - child.left - child.paddingLeft, e.y - child.top - child.paddingTop) &&
                                    child.performClick()
                                ) {
                                    return true
                                }
                            }
                        }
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
        val position = sessionPosition()
        if (position != null) {
            val location = if (viewModel.anonymous) position.location?.copy(context = null) else position.location
            val saved = position.copy(location = location, quote = null)
            outState.putString(READER_POSITION, Json.encodeToString(saved))
        }
        super.onSaveInstanceState(outState)
    }

    private val recoveryWebView =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val id = result.data?.getLongExtra(WebViewActivity.RETRY_CHAPTER_KEY, -1L) ?: return@registerForActivityResult
            if (id != -1L) viewModel.reload(id)
        }

    private fun openChapterInWebView(
        chapterId: Long? = currentChapterId,
        recover: Boolean = false,
    ) {
        if (chapterId == null) return
        val sourceId = viewModel.webSourceId ?: return
        lifecycleScope.launch {
            val url = viewModel.chapterUrl(chapterId)?.toHttpUrlOrNull()
            if (url == null) {
                Snackbar.make(binding.root, R.string.novel_chapter_unavailable, Snackbar.LENGTH_LONG).show()
                return@launch
            }
            val intent = WebViewActivity.newIntent(applicationContext, url.toString(), sourceId, viewModel.manga?.title)
            if (recover) {
                intent.removeFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                intent.putExtra(WebViewActivity.RETRY_CHAPTER_KEY, chapterId)
                recoveryWebView.launch(intent)
            } else {
                startActivity(intent)
            }
        }
    }

    private fun updateReadingModeButton(mode: Int) {
        val entry = READING_MODES.find { it.first == mode } ?: READING_MODES.first()
        binding.readingMode.setIconResource(entry.third)
    }

    private fun updateBookmarkMenu() {
        bookmarkMenuItem.isEnabled = currentChapterId != null
        bookmarkMenuItem.setTitle(if (viewModel.bookmarked(currentChapterId)) R.string.remove_bookmark else R.string.bookmark_chapter)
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
    private val highlightRevisions = mutableMapOf<Long, String>()
    private val loadingHighlights = mutableMapOf<Long, String>()
    private var selecting = false
    private var selectionAnchor: Pair<Int, Int>? = null

    private fun loadHighlights(
        chapterId: Long,
        force: Boolean = false,
    ) {
        val document = contentOf(chapterId) ?: return
        val revision = document.revision
        if (!force && (highlightRevisions[chapterId] == revision || loadingHighlights[chapterId] == revision)) return
        loadingHighlights[chapterId] = revision
        lifecycleScope.launch {
            val list =
                withContext(Dispatchers.IO) {
                    runCatching { highlightRepository.forChapter(chapterId) }.getOrDefault(emptyList()).mapNotNull { saved ->
                        document.highlightRange(saved.start, saved.end, saved.text)?.let { range ->
                            saved.copy(start = range.start, end = range.endExclusive)
                        }
                    }
                }
            if (contentOf(chapterId)?.revision != revision) return@launch
            loadingHighlights.remove(chapterId)
            highlightRevisions[chapterId] = revision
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
    private fun offsetAt(
        e: MotionEvent,
        strict: Boolean = false,
    ): Pair<Long, Int>? {
        val child = binding.recycler.findChildViewUnder(e.x, e.y) ?: return null
        val item = adapter.currentList.getOrNull(binding.recycler.getChildAdapterPosition(child)) ?: return null
        val x = e.x - child.left
        val y = e.y - child.top
        val offset =
            when (child) {
                is NovelTextBlockView -> child.offsetAt(x, y, strict)
                is NovelPageView -> child.offsetAt(x, y, strict)
                else -> null
            } ?: return null
        return item.chapterId to offset
    }

    private fun openLink(
        chapterId: Long,
        target: LinkTarget,
    ) {
        when (target) {
            is LinkTarget.Anchor -> {
                val document = contentOf(chapterId) ?: return
                val key = Uri.decode(target.id)
                val note = document.footnotes[key]
                if (!note.isNullOrBlank()) {
                    MaterialAlertDialogBuilder(this).setMessage(note).setPositiveButton(R.string.close, null).show()
                    return
                }
                val offset = document.anchors[key] ?: return
                val from = sessionPosition()
                setMenuVisible(false)
                seekTo(chapterId, offset)
                if (from != null && from.chapterId == chapterId) {
                    Snackbar
                        .make(binding.root, R.string.novel_anchor_opened, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo) { seekTo(chapterId, from.offset) }
                        .show()
                }
            }
            is LinkTarget.External -> {
                val url = target.url.toHttpUrlOrNull() ?: return
                val destination = viewModel.linkedChapter(url)
                if (destination != null) {
                    val id = destination.id ?: return
                    if (id == chapterId && url.fragment != null) {
                        openLink(chapterId, LinkTarget.Anchor(url.encodedFragment.orEmpty()))
                    } else {
                        setMenuVisible(false)
                        openChapter(destination, position = Restore(id, 0, anchor = url.fragment))
                    }
                } else {
                    openInBrowser(url.toString())
                }
            }
        }
    }

    private fun openImage(
        resource: NovelResourceResult.Reference,
        alt: String?,
    ) {
        val image =
            PhotoView(this).apply {
                contentDescription = alt?.takeIf(String::isNotBlank) ?: getString(R.string.novel_open_image)
            }
        val dialog =
            MaterialAlertDialogBuilder(this)
                .setView(image)
                .setPositiveButton(R.string.close, null)
                .setNegativeButton(R.string.save, null)
                .setNeutralButton(R.string.share, null)
                .create()
        dialog.show()
        image.minimumHeight = binding.root.height / 2
        val saveButton = dialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE)
        val shareButton = dialog.getButton(android.content.DialogInterface.BUTTON_NEUTRAL)
        saveButton.isEnabled = false
        shareButton.isEnabled = false
        val request =
            image.load(resource.uri, novelImageLoader(applicationContext)) {
                resource.headers?.let(::headers)
                size(2048)
                allowHardware(false)
                listener(
                    onSuccess = { _, result ->
                        val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                        if (bitmap != null) {
                            saveButton.setOnClickListener { exportIllustration(bitmap, share = false) }
                            shareButton.setOnClickListener { exportIllustration(bitmap, share = true) }
                            saveButton.isEnabled = true
                            shareButton.isEnabled = true
                        }
                    },
                    onError = { _, _ ->
                        dialog.setTitle(R.string.novel_image_failed)
                    },
                )
            }
        dialog.setOnDismissListener { request.dispose() }
    }

    private fun exportIllustration(
        bitmap: Bitmap,
        share: Boolean,
    ) {
        lifecycleScope.launch {
            try {
                val uri =
                    withContext(Dispatchers.IO) {
                        if (share) {
                            NovelIllustrationExport.share(applicationContext, bitmap)
                        } else {
                            NovelIllustrationExport.save(applicationContext, bitmap)
                            null
                        }
                    }
                if (uri == null) {
                    toast(R.string.novel_image_saved)
                } else {
                    val intent =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri(null, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    startActivity(Intent.createChooser(intent, getString(R.string.share)))
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (_: Exception) {
                toast(R.string.novel_image_export_failed)
            }
        }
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
            onCopy = ::copyPassage,
            onDismissed = ::clearSelection,
        ).show()
    }

    private fun copyPassage(text: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(text, text))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(R.string.novel_copied)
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
        val id = highlight.chapterId
        val document = contentOf(id)
        if (document != null && (!paged || pages[id] != null)) {
            val range = document.highlightRange(highlight.start, highlight.end, highlight.text)
            if (range !=
                null
            ) {
                showHighlighted(id, range.start, range.endExclusive)
            } else {
                seekTo(id, document.offsets.fromLegacy(highlight.start))
            }
            return
        }
        val chapter = viewModel.chapterList.find { it.id == id } ?: return
        openChapter(chapter, position = Restore(id, highlight.start, quote = highlight.text, seek = true))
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
        // The bars would cover the line found
        setMenuVisible(false)
        seekTo(chapterId, start)
        adapter.highlightColor = ColorUtils.setAlphaComponent(style.linkColor, HIGHLIGHT_ALPHA)
        adapter.highlight = NovelReaderAdapter.Highlight(chapterId, start, end)
        adapter.notifyItemRangeChanged(0, adapter.itemCount)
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
            if (chapter.id != currentChapterId) openChapter(chapter)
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
        saveProgress(leaving = isFinishing)
        saveHistory()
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
        private const val READER_POSITION = "novel_position"
        private const val ANIMATION_MILLIS = 200L
        private const val SCROLL_FRACTION = 0.85f
        private const val STYLE_DEBOUNCE_MILLIS = 60L
        private const val HIGHLIGHT_MILLIS = 2500L
        private const val HIGHLIGHT_ALPHA = 0x66

        /** Reading modes as the bottom bar offers them: preference value, label and icon. */
        private val READING_MODES =
            listOf(
                Triple(NovelReaderViewModel.MODE_CONTINUOUS, R.string.novel_mode_continuous, R.drawable.ic_reader_continuous_vertical_24dp),
                Triple(NovelReaderViewModel.MODE_CHAPTER, R.string.novel_mode_chapter, R.drawable.ic_reader_vertical_24dp),
                Triple(NovelReaderViewModel.MODE_PAGED, R.string.paged, R.drawable.ic_reader_ltr_24dp),
            )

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
