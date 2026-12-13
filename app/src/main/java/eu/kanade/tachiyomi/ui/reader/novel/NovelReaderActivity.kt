package eu.kanade.tachiyomi.ui.reader.novel

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.activity.viewModels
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
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.databinding.NovelReaderActivityBinding
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.openInBrowser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import timber.log.Timber
import kotlin.math.roundToInt

// 8SIX -->

/**
 * The novel reader: chapter text drawn natively, scrolled continuously across chapters or one chapter at a time.
 * The reading position is the offset of the first character at the top of the screen, so it reopens on the same line
 * with another font size, width or device.
 */
class NovelReaderActivity : BaseActivity<NovelReaderActivityBinding>() {
    private val viewModel by viewModels<NovelReaderViewModel>()
    private val renderer = NovelTextRenderer()
    private lateinit var adapter: NovelReaderAdapter
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var style: NovelReaderStyle

    private var menuVisible = true
    private var currentChapterId: Long? = null
    private var restoring: Pair<Long, Int>? = null
    private var layoutJob: Job? = null
    private var firstFrameLogged = false
    private val insetsController by lazy { WindowInsetsControllerCompat(window, binding.root) }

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
        binding.previousChapter.setOnClickListener { currentChapterId?.let(viewModel::previousChapter)?.let(viewModel::open) }
        binding.nextChapter.setOnClickListener { currentChapterId?.let(viewModel::nextChapter)?.let(viewModel::open) }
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
            binding.recycler.updatePadding(top = bars.top + style.verticalMargin, bottom = bars.bottom + style.verticalMargin)
            insets
        }
        setupScrolling()
        setupTaps()

        val mangaId = intent.getLongExtra(MANGA, -1)
        val chapterId = intent.getLongExtra(CHAPTER, -1)
        viewModel.init(mangaId, chapterId)
        adapter.headers = null
        binding.recycler.doOnLayout { view ->
            adapter.textWidth = view.width - 2 * style.horizontalMargin
            observe()
        }
        // Reading starts full screen, as in the manga reader; a tap shows the bars
        binding.appBar.doOnLayout { setMenuVisible(savedInstanceState?.getBoolean(MENU_VISIBLE) ?: false, animate = false) }
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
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
        val items = itemsOf(state.chapters)
        val anchor = if (restoring == null) anchor() else null
        adapter.submitList(items) {
            val target = restoring
            if (target != null && contentOf(target.first) != null) {
                restoring = null
                scrollTo(target.first, target.second)
                binding.recycler.post { Timber.d("Novel reader: restored offset %d, top is now %s", target.second, topPosition()) }
                logFirstFrame()
            } else if (anchor != null) {
                val index = items.indexOfFirst { it.key == anchor.first }
                if (index >= 0) layoutManager.scrollToPositionWithOffset(index, anchor.second)
            }
            layoutAhead(state.chapters)
            updateProgress()
        }
    }

    /** The item at the top of the list and its distance from the top, to keep it in place when items change above. */
    private fun anchor(): Pair<String, Int>? {
        val position = layoutManager.findFirstVisibleItemPosition()
        if (position == RecyclerView.NO_POSITION) return null
        val view = layoutManager.findViewByPosition(position) ?: return null
        return adapter.currentList
            .getOrNull(position)
            ?.key
            ?.let { it to view.top }
    }

    private fun itemsOf(chapters: List<NovelReaderViewModel.LoadedChapter>): List<NovelReaderItem> {
        val continuous = viewModel.continuous
        return buildList {
            chapters.forEachIndexed { index, loaded ->
                add(NovelReaderItem.Header(loaded.chapter))
                val content = loaded.content
                when {
                    loaded.error != null -> add(NovelReaderItem.Error(loaded.id, loaded.error))
                    content == null -> add(NovelReaderItem.Loading(loaded.id))
                    else ->
                        content.blocks.forEachIndexed { blockIndex, block ->
                            add(NovelReaderItem.Block(loaded.id, blockIndex, block, blockIndex == content.blocks.lastIndex))
                        }
                }
                val last = index == chapters.lastIndex
                if (content != null && (!continuous || (last && viewModel.nextChapter(loaded.id) == null))) {
                    add(NovelReaderItem.End(loaded.id, viewModel.nextChapter(loaded.id)))
                }
            }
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
                        if (block is NovelTextBlock) renderer.layout(loaded.id, index, block, width, style)
                        yield()
                    }
                }
            }
    }

    private fun contentOf(chapterId: Long) =
        viewModel.state.value.chapters
            .find { it.id == chapterId }
            ?.content

    /** Scrolls so that the line holding [offset] of the chapter is at the top. Offset 0 shows the chapter title. */
    private fun scrollTo(
        chapterId: Long,
        offset: Int,
    ) {
        val content = contentOf(chapterId) ?: return
        val items = adapter.currentList
        if (offset <= 0 || content.blocks.isEmpty()) {
            val header = items.indexOfFirst { it is NovelReaderItem.Header && it.chapterId == chapterId }
            if (header >= 0) layoutManager.scrollToPositionWithOffset(header, 0)
            return
        }
        val blockIndex = content.blockIndexAt(offset)
        val position = items.indexOfFirst { it is NovelReaderItem.Block && it.chapterId == chapterId && it.index == blockIndex }
        if (position < 0) return
        val block = content.blocks[blockIndex]
        val y =
            if (block is NovelTextBlock) {
                val layout = renderer.layout(chapterId, blockIndex, block, adapter.textWidth, style)
                layout.getLineTop(layout.getLineForOffset((offset - block.start).coerceIn(0, block.length)))
            } else {
                0
            }
        layoutManager.scrollToPositionWithOffset(position, -y)
    }

    /** The chapter and character offset at the top of the reading area. */
    private fun topPosition(): Pair<Long, Int>? {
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
                    is NovelTextBlock -> {
                        val layout = (view as? NovelTextBlockView)?.textLayout
                        if (layout ==
                            null
                        ) {
                            block.start
                        } else {
                            block.start + layout.getLineStart(layout.getLineForVertical(dy.coerceAtLeast(0)))
                        }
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
                    if (restoring != null) return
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
                    if (newState != RecyclerView.SCROLL_STATE_IDLE) return
                    saveProgress()
                    currentChapterId?.let { if (viewModel.continuous) viewModel.trimAround(it) }
                }
            },
        )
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

    /** A chapter whose last line is on screen is finished. */
    private fun checkFinished() {
        val bottom = binding.recycler.height - binding.recycler.paddingBottom
        for (position in layoutManager.findFirstVisibleItemPosition()..layoutManager.findLastVisibleItemPosition()) {
            val item = adapter.currentList.getOrNull(position) as? NovelReaderItem.Block ?: continue
            if (!item.last) continue
            val view = layoutManager.findViewByPosition(position) ?: continue
            if (view.bottom - ((view as? NovelTextBlockView)?.spaceAfter ?: 0) > bottom) continue
            val loaded =
                viewModel.state.value.chapters
                    .find { it.id == item.chapterId } ?: continue
            if (!loaded.chapter.read) {
                viewModel.saveProgress(loaded.chapter, loaded.content?.length ?: 0, finished = true)
            }
        }
    }

    private fun saveProgress() {
        val (chapterId, offset) = topPosition() ?: return
        val loaded =
            viewModel.state.value.chapters
                .find { it.id == chapterId } ?: return
        if (loaded.content == null) return
        Timber.d("Novel reader: saving offset %d", offset)
        viewModel.saveProgress(loaded.chapter, offset, finished = false)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTaps() {
        val detector =
            GestureDetector(
                this,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                        val child = binding.recycler.findChildViewUnder(e.x, e.y)
                        val type = child?.let { binding.recycler.getChildViewHolder(it).itemViewType }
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
                    detector.onTouchEvent(e)
                    return false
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
