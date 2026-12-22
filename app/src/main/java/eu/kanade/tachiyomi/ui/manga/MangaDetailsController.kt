package eu.kanade.tachiyomi.ui.manga

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.service.chooser.ChooserAction
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.ColorInt
import androidx.annotation.FloatRange
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ActionMode
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.SearchView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type.systemBars
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePaddingRelative
import androidx.palette.graphics.Palette
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.bluelinelabs.conductor.ControllerChangeHandler
import com.bluelinelabs.conductor.ControllerChangeType
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.davidea.flexibleadapter.SelectableAdapter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Category
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.database.models.isNovel
import eu.kanade.tachiyomi.data.download.DownloadJob
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.data.image.coil.getBestColor
import eu.kanade.tachiyomi.data.merge.MergeManager
import eu.kanade.tachiyomi.data.merge.MergedMangaReference
import eu.kanade.tachiyomi.data.notification.NotificationReceiver
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.data.track.model.TrackSearch
import eu.kanade.tachiyomi.databinding.MangaDetailsControllerBinding
import eu.kanade.tachiyomi.novel.epub.NovelEpubExporter
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.source.icon
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.source.online.all.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.ui.base.MaterialMenuSheet
import eu.kanade.tachiyomi.ui.base.SmallToolbarInterface
import eu.kanade.tachiyomi.ui.base.controller.BaseCoroutineController
import eu.kanade.tachiyomi.ui.base.controller.DialogController
import eu.kanade.tachiyomi.ui.base.holder.BaseFlexibleViewHolder
import eu.kanade.tachiyomi.ui.library.FilteredLibraryController
import eu.kanade.tachiyomi.ui.library.LibraryController
import eu.kanade.tachiyomi.ui.main.FloatingSearchInterface
import eu.kanade.tachiyomi.ui.main.HingeSupportedController
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.main.SearchActivity
import eu.kanade.tachiyomi.ui.manga.chapter.BookmarkColorDialog
import eu.kanade.tachiyomi.ui.manga.chapter.ChapterHolder
import eu.kanade.tachiyomi.ui.manga.chapter.ChapterItem
import eu.kanade.tachiyomi.ui.manga.chapter.ChaptersSortBottomSheet
import eu.kanade.tachiyomi.ui.manga.chapter.ScanlatorsSheet
import eu.kanade.tachiyomi.ui.manga.track.TrackItem
import eu.kanade.tachiyomi.ui.manga.track.TrackingBottomSheet
import eu.kanade.tachiyomi.ui.migration.MergeSearchController
import eu.kanade.tachiyomi.ui.migration.manga.design.PreMigrationController
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.ui.recents.RecentsController
import eu.kanade.tachiyomi.ui.security.SecureActivityDelegate
import eu.kanade.tachiyomi.ui.source.BrowseController
import eu.kanade.tachiyomi.ui.source.browse.BrowseSourceController
import eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchController
import eu.kanade.tachiyomi.ui.webview.WebViewActivity
import eu.kanade.tachiyomi.util.addOrRemoveToFavorites
import eu.kanade.tachiyomi.util.chapter.ChapterFilter
import eu.kanade.tachiyomi.util.chapter.ChapterSort
import eu.kanade.tachiyomi.util.chapter.ChapterUtil
import eu.kanade.tachiyomi.util.chapter.ScanlatorCoverage
import eu.kanade.tachiyomi.util.chapter.updateTrackChapterMarkedAsRead
import eu.kanade.tachiyomi.util.isLocal
import eu.kanade.tachiyomi.util.moveCategories
import eu.kanade.tachiyomi.util.storage.DiskUtil
import eu.kanade.tachiyomi.util.storage.getUriCompat
import eu.kanade.tachiyomi.util.system.activityOptionsBackgroundOptions
import eu.kanade.tachiyomi.util.system.addCheckBoxPrompt
import eu.kanade.tachiyomi.util.system.clipboardHasImage
import eu.kanade.tachiyomi.util.system.clipboardManager
import eu.kanade.tachiyomi.util.system.contextCompatColor
import eu.kanade.tachiyomi.util.system.coverAlertDialog
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getClipboardImageUri
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.ignoredSystemInsets
import eu.kanade.tachiyomi.util.system.isConnectedToWifi
import eu.kanade.tachiyomi.util.system.isInNightMode
import eu.kanade.tachiyomi.util.system.isLandscape
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.isPromptChecked
import eu.kanade.tachiyomi.util.system.isTablet
import eu.kanade.tachiyomi.util.system.launchIO
import eu.kanade.tachiyomi.util.system.launchUI
import eu.kanade.tachiyomi.util.system.rootWindowInsetsCompat
import eu.kanade.tachiyomi.util.system.setCustomTitleAndMessage
import eu.kanade.tachiyomi.util.system.timeSpanFromNow
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.withUIContext
import eu.kanade.tachiyomi.util.view.GroupedRowDivider
import eu.kanade.tachiyomi.util.view.activityBinding
import eu.kanade.tachiyomi.util.view.backgroundColor
import eu.kanade.tachiyomi.util.view.copyToClipboard
import eu.kanade.tachiyomi.util.view.findChild
import eu.kanade.tachiyomi.util.view.getText
import eu.kanade.tachiyomi.util.view.gradientBackgroundColor
import eu.kanade.tachiyomi.util.view.isControllerVisible
import eu.kanade.tachiyomi.util.view.previousController
import eu.kanade.tachiyomi.util.view.requestFilePermissionsSafe
import eu.kanade.tachiyomi.util.view.scrollViewWith
import eu.kanade.tachiyomi.util.view.setOnQueryTextChangeListener
import eu.kanade.tachiyomi.util.view.setStyle
import eu.kanade.tachiyomi.util.view.setTextColorAlpha
import eu.kanade.tachiyomi.util.view.snack
import eu.kanade.tachiyomi.util.view.toolbarHeight
import eu.kanade.tachiyomi.util.view.withFadeTransaction
import eu.kanade.tachiyomi.widget.LinearLayoutManagerAccurateOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

class MangaDetailsController :
    BaseCoroutineController<MangaDetailsControllerBinding, MangaDetailsPresenter>,
    FlexibleAdapter.OnItemClickListener,
    FlexibleAdapter.OnItemLongClickListener,
    ActionMode.Callback,
    MangaDetailsAdapter.MangaDetailsInterface,
    SmallToolbarInterface,
    HingeSupportedController,
    FlexibleAdapter.OnItemMoveListener {
    constructor(
        manga: Manga?,
        fromCatalogue: Boolean = false,
        smartSearchConfig: BrowseController.SmartSearchConfig? = null,
        update: Boolean = false,
        shouldLockIfNeeded: Boolean = false,
    ) : super(
        Bundle().apply {
            putLong(MANGA_EXTRA, manga?.id ?: 0)
            putBoolean(FROM_CATALOGUE_EXTRA, fromCatalogue)
            putParcelable(SMART_SEARCH_CONFIG_EXTRA, smartSearchConfig)
            putBoolean(UPDATE_EXTRA, update)
        },
    ) {
        this.manga = manga
        if (manga != null) {
            source = Injekt.get<SourceManager>().getOrStub(manga.source)
        }
        this.shouldLockIfNeeded = shouldLockIfNeeded
        presenter = MangaDetailsPresenter(manga!!, source!!)
    }

    constructor(mangaId: Long) : this(
        Injekt.get<DatabaseHelper>().getManga(mangaId).executeAsBlocking(),
    )

    constructor(bundle: Bundle) : this(bundle.getLong(MANGA_EXTRA)) {
        val notificationId = bundle.getInt("notificationId", -1)
        val context = applicationContext ?: return
        if (notificationId > -1) {
            NotificationReceiver.dismissNotification(
                context,
                notificationId,
                bundle.getInt("groupId", 0),
            )
        }
    }

    private var manga: Manga? = null
    private var source: Source? = null
    private var colorAnimator: ValueAnimator? = null
    override val presenter: MangaDetailsPresenter
    private var themeColors = MangaDetailsColors()
    private var headerColor: Int? = null
    private var chapterDivider: GroupedRowDivider? = null
    private var toolbarIsColored = false
    private var snack: Snackbar? = null
    val shouldLockIfNeeded: Boolean
    val fromCatalogue = args.getBoolean(FROM_CATALOGUE_EXTRA, false)
    private var trackingBottomSheet: TrackingBottomSheet? = null
    private var startingRangeChapterPos: Int? = null
    private var rangeMode: RangeMode? = null
    private var editMangaDialog: EditMangaDialog? = null
    var refreshTracker: Int? = null
    private var chapterPopupMenu: Pair<Int, PopupMenu>? = null
    private var isPushing = true

    // Prevents the favorite button's drag-to-open popup from firing underneath
    // the categories sheet when a long press opens it mid-gesture
    private var blockFavoriteButtonDrag = false

    // Tablet Layout
    var isTablet = false
    private var tabletAdapter: MangaDetailsAdapter? = null

    private var query = ""
    private var adapter: MangaDetailsAdapter? = null

    private var actionMode: ActionMode? = null

    private var headerHeight = 0
    private var fullCoverActive = false
    var returningFromReader = false
    private var floatingActionMode: android.view.ActionMode? = null

    override fun getTitle(): String? = manga?.title

    override fun getIncognitoSourceId(): Long? = manga?.source

    override fun createBinding(inflater: LayoutInflater) = MangaDetailsControllerBinding.inflate(inflater)

    //region UI Methods
    override fun onViewCreated(view: View) {
        super.onViewCreated(view)
        themeColors = themeColors.copy(cover = null)
        fullCoverActive = false
        setAccentColorValue()
        setHeaderColorValue()
        setBackgroundColorValue()

        setTabletMode(view)
        setRecycler(view)
        setPaletteColor()
        adapter?.fastScroller = binding.fastScroller
        binding.fastScroller.addOnScrollStateChangeListener {
            activityBinding?.appBar?.y = 0f
        }

        presenter.onFirstLoad()
        // 8SIX -->
        loadSuggestions()
        // 8SIX <--
        binding.swipeRefresh.isRefreshing = presenter.isLoading
        binding.swipeRefresh.setOnRefreshListener { presenter.refreshAll() }
        updateToolbarTitleAlpha()
        if (presenter.preferences.themeMangaDetails()) {
            setItemColors()
        }
        requestFilePermissionsSafe(301, presenter.preferences, presenter.manga.isLocal())
    }

    private fun setAccentColorValue(colorToUse: Int? = null) {
        val context = view?.context ?: return
        setCoverColorValue(colorToUse)
        val newAccentColor =
            if (presenter.preferences.themeMangaDetails()) {
                (colorToUse ?: manga?.vibrantCoverColor)?.let {
                    val luminance = ColorUtils.calculateLuminance(it).toFloat()
                    if (if (!context.isInNightMode()) luminance > 0.4 else luminance <= 0.6) {
                        ColorUtils.blendARGB(
                            it,
                            context.contextCompatColor(R.color.colorOnDownloadBadgeDayNight),
                            (if (!context.isInNightMode()) luminance else -(luminance - 1)) * if (context.isInNightMode()) 0.33f else 0.5f,
                        )
                    } else {
                        it
                    }
                }
            } else {
                null
            }
        themeColors = themeColors.copy(accent = newAccentColor)
        chapterDivider?.accentColor = newAccentColor
    }

    private fun setCoverColorValue(colorToUse: Int? = null) {
        val context = view?.context ?: return
        val colorBack = context.getResourceColor(R.attr.background)
        val newCoverColor =
            (
                if (presenter.preferences.themeMangaDetails()) {
                    (colorToUse ?: manga?.vibrantCoverColor)
                } else {
                    ColorUtils.blendARGB(
                        context.getResourceColor(R.attr.colorPrimary),
                        colorBack,
                        0.5f,
                    )
                }
            )?.let {
                // this makes the color more consistent regardless of theme
                val dominant = it
                val domLum = ColorUtils.calculateLuminance(dominant)
                val lumWrongForTheme =
                    (if (context.isInNightMode()) domLum > 0.8 else domLum <= 0.2)
                ColorUtils.blendARGB(
                    it,
                    colorBack,
                    if (lumWrongForTheme) 0.9f else 0.7f,
                )
            }
        themeColors = themeColors.copy(cover = newCoverColor)
    }

    private fun setRefreshStyle() {
        with(binding.swipeRefresh) {
            if (presenter.preferences.themeMangaDetails() && themeColors.accent != null && headerColor != null) {
                val newColor =
                    makeColorFrom(
                        hueOf = themeColors.accent!!,
                        satAndLumOf = context.getResourceColor(R.attr.actionBarTintColor),
                    )
                setColorSchemeColors(newColor)
                setProgressBackgroundColorSchemeColor(headerColor!!)
            } else {
                setStyle()
            }
        }
    }

    private fun setHeaderColorValue(colorToUse: Int? = null) {
        val context = view?.context ?: return
        headerColor =
            if (presenter.preferences.themeMangaDetails()) {
                (colorToUse ?: manga?.vibrantCoverColor)?.let { color ->
                    val newColor =
                        makeColorFrom(color, context.getResourceColor(R.attr.colorSurfaceContainer))
                    activityBinding?.navBar?.backgroundColor =
                        ColorUtils.setAlphaComponent(
                            newColor,
                            Color.alpha(activityBinding?.navBar?.backgroundColor ?: Color.BLACK),
                        )
                    newColor
                }
            } else {
                null
            }
        setRefreshStyle()
    }

    /** Shifts the page background's hue to match the cover's accent color, keeping its saturation/lightness */
    private fun setBackgroundColorValue(colorToUse: Int? = null) {
        val context = view?.context ?: return
        val baseBackground = context.getResourceColor(R.attr.background)
        val newBackgroundColor =
            if (presenter.preferences.themeMangaDetails()) {
                (colorToUse ?: manga?.vibrantCoverColor)?.let {
                    makeColorFrom(hueOf = it, satAndLumOf = baseBackground)
                }
            } else {
                null
            }
        themeColors = themeColors.copy(background = newBackgroundColor)
        val newColor = newBackgroundColor ?: baseBackground
        binding.root.setBackgroundColor(newColor)
        binding.swipeRefresh.setBackgroundColor(newColor)
        binding.recycler.setBackgroundColor(newColor)
        binding.tabletRecycler.setBackgroundColor(newColor)
        binding.tabletOverlay.setBackgroundColor(newColor)
    }

    @ColorInt
    private fun makeColorFrom(
        @ColorInt hueOf: Int,
        @ColorInt satAndLumOf: Int,
    ): Int {
        val satLumArray = FloatArray(3)
        val hueArray = FloatArray(3)
        ColorUtils.colorToHSL(satAndLumOf, satLumArray)
        ColorUtils.colorToHSL(hueOf, hueArray)
        return ColorUtils.HSLToColor(
            floatArrayOf(
                hueArray[0],
                satLumArray[1],
                satLumArray[2],
            ),
        )
    }

    private fun setItemColors() {
        getHeader()?.updateColors()
        if ((adapter?.itemCount ?: 0) > 1) {
            if (isTablet) {
                val chapterHolder = binding.recycler.findViewHolderForAdapterPosition(0) as? MangaHeaderHolder
                chapterHolder?.updateColors()
            }
            (presenter.chapters).forEach { chapter ->
                val chapterHolder =
                    binding.recycler.findViewHolderForItemId(chapter.id!!) as? ChapterHolder
                        ?: return@forEach
                chapterHolder.notifyStatus(
                    chapter.status,
                    isLocked(),
                    chapter.progress,
                )
            }
        }
    }

    /** Check if device is tablet, and use a second recycler to hold the details header if so */
    private fun setTabletMode(view: View) {
        isTablet = view.context.isTablet() && view.context.isLandscape()
        binding.tabletOverlay.isVisible = isTablet
        binding.tabletRecycler.isVisible = isTablet
        binding.tabletDivider.isVisible = isTablet
        if (isTablet) {
            binding.tabletRecycler.itemAnimator = null
            binding.recycler.updateLayoutParams<ViewGroup.LayoutParams> { width = 0 }
            tabletAdapter = MangaDetailsAdapter(this)
            binding.tabletRecycler.adapter = tabletAdapter
            binding.tabletRecycler.layoutManager = LinearLayoutManager(view.context)
            updateForHinge()
        }
    }

    override fun updateForHinge() {
        if (isTablet) {
            val hingeGapSize = (activity as? MainActivity)?.hingeGapSize?.takeIf { it > 0 }
            if (hingeGapSize != null) {
                binding.tabletDivider.updateLayoutParams<ViewGroup.LayoutParams> {
                    width = hingeGapSize
                }
                binding.tabletRecycler.updateLayoutParams<ConstraintLayout.LayoutParams> {
                    matchConstraintPercentWidth = 1f
                    width = 0
                    matchConstraintDefaultWidth =
                        ConstraintLayout.LayoutParams.MATCH_CONSTRAINT_SPREAD
                }
                val swipeCircle = binding.swipeRefresh.findChild<ImageView>()
                swipeCircle?.translationX =
                    (activity!!.window.decorView.width / 2 + hingeGapSize) /
                    2f
            } else {
                binding.tabletRecycler.updateLayoutParams<ConstraintLayout.LayoutParams> { matchConstraintPercentWidth = 0.4f }
            }
        }
    }

    override fun onDestroyView(view: View) {
        snack?.dismiss()
        adapter = null
        finishFloatingActionMode()
        trackingBottomSheet?.dismiss()
        trackingBottomSheet = null
        super.onDestroyView(view)
    }

    /** Set adapter, insets, and scroll listener for recycler view */
    @SuppressLint("ClickableViewAccessibility")
    private fun setRecycler(view: View) {
        adapter = MangaDetailsAdapter(this)

        binding.recycler.adapter = adapter
        adapter?.isSwipeEnabled = true
        binding.recycler.layoutManager = LinearLayoutManagerAccurateOffset(view.context)
        val divider = GroupedRowDivider(view.context, isGroupedRow = { it is ChapterHolder }, maskGapWithBackground = false)
        divider.accentColor = themeColors.accent
        chapterDivider = divider
        binding.recycler.addItemDecoration(divider)
        binding.recycler.setHasFixedSize(true)
        val appbarHeight = activityBinding?.appBar?.attrToolbarHeight ?: 0
        val offset = 10.dpToPx
        binding.swipeRefresh.setDistanceToTriggerSync(70.dpToPx)

        if (isTablet) {
            val tHeight = toolbarHeight.takeIf { (it ?: 0) > 0 } ?: appbarHeight
            val insetsCompat =
                view.rootWindowInsetsCompat ?: activityBinding?.root?.rootWindowInsetsCompat
            headerHeight = tHeight + (insetsCompat?.getInsets(systemBars())?.top ?: 0)
            binding.recycler.updatePaddingRelative(top = headerHeight + 4.dpToPx)
        }
        scrollViewWith(
            binding.recycler,
            padBottom = true,
            customPadding = true,
            swipeRefreshLayout = binding.swipeRefresh,
            afterInsets = { insets ->
                setInsets(insets, appbarHeight, offset)
            },
            liftOnScroll = {
                colorToolbar(it)
            },
        )
        binding.recycler.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int,
                ) {
                    super.onScrolled(recyclerView, dx, dy)
                    // 8SIX: the reading button shrinks to its icon while scrolling down, like Komikku's
                    if (dy > 4) {
                        binding.readFab.shrink()
                    } else if (dy < -4) {
                        binding.readFab.extend()
                    }
                    if (!isTablet) {
                        updateToolbarTitleAlpha(isScrollingDown = dy > 0 && !binding.root.context.isTablet())
                        val atTop = !recyclerView.canScrollVertically(-1)
                        val tY = getHeader()?.binding?.backdrop?.translationY ?: 0f
                        getHeader()?.binding?.backdrop?.translationY = max(0f, tY + dy * 0.25f)
                        if (atTop) getHeader()?.binding?.backdrop?.translationY = 0f
                    }
                }

                override fun onScrollStateChanged(
                    recyclerView: RecyclerView,
                    newState: Int,
                ) {
                    val atTop = !recyclerView.canScrollVertically(-1)
                    updateToolbarTitleAlpha()
                    if (atTop) getHeader()?.binding?.backdrop?.translationY = 0f
                }
            },
        )

        binding.readFab.setOnClickListener { readNextChapter(it) }

        binding.touchView.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                finishFloatingActionMode()
                val hingeGapSize = (activity as? MainActivity)?.hingeGapSize?.takeIf { it > 0 }
                if (hingeGapSize != null) {
                    val swipeCircle = binding.swipeRefresh.findChild<ImageView>()
                    swipeCircle?.translationX = (binding.root.width / 2 + hingeGapSize) / 2 *
                        (if (event.x > binding.root.width / 2) 1 else -1).toFloat()
                }
            }
            false
        }
    }

    private fun finishFloatingActionMode() {
        floatingActionMode ?: return
        floatingActionMode?.finish()
        floatingActionMode = null
    }

    private fun setInsets(
        insets: WindowInsetsCompat,
        appbarHeight: Int,
        offset: Int,
    ) {
        val systemInsets = insets.ignoredSystemInsets
        // 8SIX: room under the last chapter for the floating reading button
        binding.recycler.updatePaddingRelative(bottom = systemInsets.bottom + 2.dpToPx + 72.dpToPx)
        binding.readFab.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = systemInsets.bottom + 16.dpToPx }
        binding.tabletRecycler.updatePaddingRelative(bottom = systemInsets.bottom)
        val tHeight = toolbarHeight.takeIf { (it ?: 0) > 0 } ?: appbarHeight
        headerHeight = tHeight + systemInsets.top
        binding.swipeRefresh.setProgressViewOffset(false, (-40).dpToPx, headerHeight + offset)
        if (isTablet) {
            binding.tabletOverlay.updateLayoutParams<ViewGroup.LayoutParams> {
                height = headerHeight
            }
            // 4dp extra to line up chapter header and manga header
            binding.recycler.updatePaddingRelative(top = headerHeight + 4.dpToPx)
        }
        getHeader()?.setTopHeight(headerHeight)
        binding.fastScroller.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = headerHeight
            bottomMargin = systemInsets.bottom
        }
        binding.fastScroller.scrollOffset = headerHeight
    }

    /** Set the toolbar to fully transparent or colored and translucent */
    private fun colorToolbar(
        isColor: Boolean,
        animate: Boolean = true,
    ) {
        if (isColor == toolbarIsColored || (isTablet && isColor)) return
        val activity = activity ?: return
        toolbarIsColored = isColor
        if (isControllerVisible) setTitle()
        if (actionMode != null) {
            return
        }
        val scrollingColor = headerColor ?: activity.getResourceColor(R.attr.colorSurfaceContainer)
        val topColor = ColorUtils.setAlphaComponent(scrollingColor, 0)
        val statusColor = themeColors.background ?: activity.getResourceColor(R.attr.background)
        colorAnimator?.cancel()
        activityBinding?.statusBar?.gradientBackgroundColor =
            if (toolbarIsColored) statusColor else Color.TRANSPARENT
        if (animate) {
            val cA =
                ValueAnimator.ofFloat(
                    if (toolbarIsColored) 0f else 1f,
                    if (toolbarIsColored) 1f else 0f,
                )
            colorAnimator = cA
            colorAnimator?.duration = 250 // milliseconds
            colorAnimator?.addUpdateListener { animator ->
                activityBinding?.appBar?.setBackgroundColor(
                    ColorUtils.blendARGB(
                        topColor,
                        scrollingColor,
                        animator.animatedValue as Float,
                    ),
                )
            }
            cA.start()
        } else {
            activityBinding?.appBar?.setBackgroundColor(if (toolbarIsColored) scrollingColor else topColor)
        }
    }

    /** Get the color of the manga cover*/
    fun setPaletteColor() {
        val view = view ?: return

        val request =
            ImageRequest
                .Builder(view.context)
                .data(presenter.manga)
                .allowHardware(false)
                // 8SIX -->
                // Palette scales any bitmap down to about 112x112 before reading it, so a full size
                // decode only cost memory (several MB per cover) and garbage collection
                .size(PALETTE_DECODE_SIZE)
                // 8SIX <--
                // Kept out of the entry the grid reads
                .memoryCachePolicy(CachePolicy.READ_ONLY)
                .memoryCacheKey(presenter.manga.key())
                .target(
                    onSuccess = { drawable ->
                        val bitmap = (drawable as? BitmapDrawable)?.bitmap
                        // Generate the Palette on a background thread.
                        if (bitmap != null) {
                            Palette.from(bitmap).generate {
                                if (it == null) return@generate
                                if (presenter.preferences.themeMangaDetails()) {
                                    launchUI {
                                        view.context.getResourceColor(R.attr.colorPrimary)
                                        val vibrantColor = it.getBestColor() ?: return@launchUI
                                        manga?.vibrantCoverColor = vibrantColor
                                        setAccentColorValue(vibrantColor)
                                        setHeaderColorValue(vibrantColor)
                                        setBackgroundColorValue(vibrantColor)
                                        setItemColors()
                                    }
                                } else {
                                    setCoverColorValue()
                                    setBackgroundColorValue()
                                    themeColors.background?.let { color -> getHeader()?.setBackDrop(color) }
                                }
                            }
                        }
                        binding.mangaCoverFull.setImageDrawable(drawable)
                        getHeader()?.updateCover(manga!!)
                    },
                    onError = {
                        val file = presenter.coverCache.getCoverFile(manga!!)
                        if (file.exists()) {
                            file.delete()
                            setPaletteColor()
                        }
                    },
                ).build()
        view.context.imageLoader.enqueue(request)
    }

    private fun setStatusBarAndToolbar() {
        val scrollingColor = headerColor ?: activity!!.getResourceColor(R.attr.colorSurfaceContainer)
        val statusColor = themeColors.background ?: activity!!.getResourceColor(R.attr.background)
        activityBinding?.statusBar?.gradientBackgroundColor =
            if (toolbarIsColored) statusColor else Color.TRANSPARENT
        activityBinding?.appBar?.setBackgroundColor(
            if (toolbarIsColored) scrollingColor else Color.TRANSPARENT,
        )
    }

    //endregion

    //region Lifecycle methods
    override fun onActivityResumed(activity: Activity) {
        super.onActivityResumed(activity)
        if (adapter != null && !isPushing) {
            presenter.isLockedFromSearch =
                shouldLockIfNeeded &&
                SecureActivityDelegate.shouldBeLocked()
            presenter.headerItem.isLocked = presenter.isLockedFromSearch
            manga!!.thumbnail_url = presenter.refreshMangaFromDb().thumbnail_url
            presenter.fetchChapters(refreshTracker == null)
            if (refreshTracker != null) {
                trackingBottomSheet?.refreshItem(refreshTracker ?: 0)
                presenter.refreshTracking(trackIndex = refreshTracker)
                refreshTracker = null
            }
            // fetch cover again in case the user set a new cover while reading
            setPaletteColor()
        }
        if (isControllerVisible) {
            setStatusBarAndToolbar()
            val searchView =
                activityBinding
                    ?.toolbar
                    ?.menu
                    ?.findItem(R.id.action_search)
                    ?.actionView as? SearchView
            searchView?.post {
                setSearchViewListener(searchView)
            }
        }
    }

    override fun onAttach(view: View) {
        super.onAttach(view)
        if (!returningFromReader) return
        returningFromReader = false
        // 8SIX: read off the main thread (it used to block it for up to a second while the reader closed) and applied
        // without animation as soon as it's in; the list shows the previous state for those few milliseconds
        viewScope.launch {
            val chapters = withTimeoutOrNull(1.seconds) { presenter.getChaptersNow() } ?: return@launch
            val itemAnimator = binding.recycler.itemAnimator
            binding.recycler.itemAnimator = null
            tabletAdapter?.notifyItemChanged(0)
            adapter?.setChapters(chapters)
            addMangaHeader()
            binding.recycler.itemAnimator = itemAnimator
        }
    }

    override fun onChangeStarted(
        handler: ControllerChangeHandler,
        type: ControllerChangeType,
    ) {
        super.onChangeStarted(handler, type)
        isPushing = true
        if (type.isEnter) {
            if (isControllerVisible) {
                activityBinding?.appBar?.y = 0f
                activityBinding?.appBar?.updateAppBarAfterY(binding.recycler)
                updateToolbarTitleAlpha(0f)
                setStatusBarAndToolbar()
            }
        } else {
            floatingActionMode?.finish()
            floatingActionMode = null
            if (router.backstack.lastOrNull()?.controller is DialogController) {
                return
            }
            colorAnimator?.cancel()

            getHeader()?.clearDescFocus()
            val colorSurface =
                activity?.getResourceColor(
                    R.attr.colorSurface,
                ) ?: Color.BLACK
            if (router.backstackSize > 0 &&
                router.backstack.last().controller !is MangaDetailsController
            ) {
                if (router.backstack.last().controller !is FloatingSearchInterface) {
                    activityBinding?.appBar?.setBackgroundColor(colorSurface)
                }
                activityBinding?.statusBar?.gradientBackgroundColor =
                    activity?.getColor(R.color.status_bar) ?: colorSurface
            }
        }
    }

    override fun onChangeEnded(
        changeHandler: ControllerChangeHandler,
        type: ControllerChangeType,
    ) {
        super.onChangeEnded(changeHandler, type)
        isPushing = false
        if (type == ControllerChangeType.PUSH_ENTER) {
            binding.swipeRefresh.isRefreshing = presenter.isLoading
        }
        if (!type.isEnter) {
            activityBinding?.root?.clearFocus()
        }
    }
    //endregion

    fun isNotOnline(showSnackbar: Boolean = true): Boolean {
        if (activity == null || !activity!!.isOnline()) {
            if (showSnackbar) view?.snack(R.string.no_network_connection)
            return true
        }
        return false
    }

    fun showError(message: String) {
        binding.swipeRefresh.isRefreshing = presenter.isLoading
        view?.snack(message)
    }

    fun showChaptersRemovedPopup(deletedChapters: List<ChapterItem>) {
        val context = activity ?: return
        val deleteRemovedPref = presenter.preferences.deleteRemovedChapters()
        when (deleteRemovedPref.get()) {
            2 -> {
                presenter.deleteChapters(deletedChapters, false)
                return
            }
            1 -> return
            else -> {
                val chapterNames = deletedChapters.map { it.name }
                context
                    .coverAlertDialog(themeColors.accent)
                    .setCustomTitleAndMessage(
                        R.string.chapters_removed,
                        context.resources.getQuantityString(
                            R.plurals.deleted_chapters,
                            deletedChapters.size,
                            deletedChapters.size,
                            if (deletedChapters.size > 5) {
                                "${chapterNames.take(5 - 1).joinToString(", ")}, " +
                                    context.resources.getQuantityString(
                                        R.plurals.notification_and_n_more,
                                        (chapterNames.size - (4 - 1)),
                                        (chapterNames.size - (4 - 1)),
                                    )
                            } else {
                                chapterNames.joinToString(", ")
                            },
                        ),
                    ).setPositiveButton(R.string.delete) { dialog, _ ->
                        presenter.deleteChapters(deletedChapters, false)
                        if (dialog.isPromptChecked) deleteRemovedPref.set(2)
                    }.setNegativeButton(R.string.keep) { dialog, _ ->
                        if (dialog.isPromptChecked) deleteRemovedPref.set(1)
                    }.setCancelable(false)
                    .addCheckBoxPrompt(R.string.remember_this_choice)
                    .show()
            }
        }
    }

    fun setRefresh(enabled: Boolean) {
        binding.swipeRefresh.isRefreshing = enabled
    }

    //region Recycler methods
    fun updateChapterDownload(download: Download) {
        getHolder(download.chapter)?.notifyStatus(
            download.status,
            presenter.isLockedFromSearch,
            download.progress,
            true,
        )
    }

    private fun getHolder(chapter: Chapter): ChapterHolder? = binding.recycler.findViewHolderForItemId(chapter.id!!) as? ChapterHolder

    private fun getHeader(): MangaHeaderHolder? =
        if (isTablet) {
            binding.tabletRecycler.findViewHolderForAdapterPosition(0) as? MangaHeaderHolder
        } else {
            binding.recycler.findViewHolderForAdapterPosition(0) as? MangaHeaderHolder
        }

    fun updateHeader() {
        binding.swipeRefresh.isRefreshing = presenter.isLoading
        adapter?.setChapters(presenter.chapters)
        tabletAdapter?.notifyItemChanged(0)
        addMangaHeader()
        updateMenuVisibility(activityBinding?.toolbar?.menu)
    }

    fun updateChapters(
        chapters: List<ChapterItem>,
        // 8SIX -->
        animate: Boolean = true,
        // 8SIX <--
    ) {
        view ?: return
        binding.swipeRefresh.isRefreshing = presenter.isLoading
        if (presenter.chapters.isEmpty() && fromCatalogue && !presenter.hasRequested) {
            launchUI { binding.swipeRefresh.isRefreshing = true }
            presenter.fetchChaptersFromSource()
        }
        tabletAdapter?.notifyItemChanged(0)
        // 8SIX -->
        // The first fill lands mid push-animation: drop the item animator so rows simply appear
        val itemAnimator = binding.recycler.itemAnimator
        if (!animate) binding.recycler.itemAnimator = null
        adapter?.setChapters(chapters)
        addMangaHeader()
        if (!animate) binding.recycler.post { if (view != null) binding.recycler.itemAnimator = itemAnimator }
        // 8SIX <--
        colorToolbar(binding.recycler.canScrollVertically(-1))
        updateMenuVisibility(activityBinding?.toolbar?.menu)
    }

    private fun addMangaHeader() {
        if (tabletAdapter?.scrollableHeaders?.isEmpty() == true) {
            tabletAdapter?.removeAllScrollableHeaders()
            tabletAdapter?.addScrollableHeader(presenter.headerItem)
            adapter?.removeAllScrollableHeaders()
            adapter?.addScrollableHeader(presenter.tabletChapterHeaderItem!!)
        } else if (!isTablet && adapter?.scrollableHeaders?.isEmpty() == true) {
            adapter?.removeAllScrollableHeaders()
            adapter?.addScrollableHeader(presenter.headerItem)
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    fun refreshAdapter() = adapter?.notifyDataSetChanged()

    override fun onItemClick(
        view: View?,
        position: Int,
    ): Boolean {
        val chapterItem = (adapter?.getItem(position) as? ChapterItem) ?: return false
        val chapter = chapterItem.chapter
        if (actionMode != null) {
            if (startingRangeChapterPos == null) {
                adapter?.addSelection(position)
                (binding.recycler.findViewHolderForAdapterPosition(position) as? BaseFlexibleViewHolder)
                    ?.toggleActivation()
                (binding.recycler.findViewHolderForAdapterPosition(position) as? ChapterHolder)
                    ?.notifyStatus(Download.State.CHECKED, false, 0)
                startingRangeChapterPos = position
                actionMode?.invalidate()
            } else {
                val rangeMode = rangeMode ?: return false
                val startingPosition = startingRangeChapterPos ?: return false
                val rangeStart = minOf(startingPosition, position)
                val rangeEnd = maxOf(startingPosition, position)
                val chapterList = (rangeStart..rangeEnd).mapNotNull { adapter?.getItem(it) as? ChapterItem }
                when (rangeMode) {
                    RangeMode.Download -> downloadChapters(chapterList)
                    RangeMode.RemoveDownload ->
                        massDeleteChapters(
                            chapterList.filter { it.status != Download.State.NOT_DOWNLOADED },
                            false,
                        )
                    RangeMode.Read -> markAsRead(chapterList)
                    RangeMode.Unread -> markAsUnread(chapterList)
                }
                presenter.fetchChapters(false)
                adapter?.removeSelection(startingPosition)
                (binding.recycler.findViewHolderForAdapterPosition(startingPosition) as? BaseFlexibleViewHolder)
                    ?.toggleActivation()
                startingRangeChapterPos = null
                this.rangeMode = null
                destroyActionModeIfNeeded()
            }
            return false
        }
        openChapter(chapter, view)

        return false
    }

    override fun onItemLongClick(position: Int) {
        val adapter = adapter ?: return
        val item = (adapter.getItem(position) as? ChapterItem) ?: return
        val activity = activity ?: return
        val descending = presenter.sortDescending()
        // 8SIX -->
        // Grouped: this chapter, then the bulk marks, then the rest; with the chapter's own details
        val locked = presenter.isLockedFromSearch
        val items = mutableListOf<MaterialMenuSheet.MenuSheetItem>()
        if (!locked) {
            items +=
                MaterialMenuSheet.MenuSheetItem(
                    ITEM_TOGGLE_READ,
                    if (item.read) R.drawable.ic_eye_off_24dp else R.drawable.ic_eye_24dp,
                    if (item.read) R.string.mark_as_unread else R.string.mark_as_read,
                )
            items +=
                MaterialMenuSheet.MenuSheetItem(
                    ITEM_TOGGLE_BOOKMARK,
                    if (item.bookmark) R.drawable.ic_bookmark_off_24dp else R.drawable.ic_bookmark_border_24dp,
                    if (item.bookmark) R.string.remove_bookmark else R.string.bookmark_chapter,
                )
            if (!presenter.manga.isLocal()) {
                val notDownloaded = item.status == Download.State.NOT_DOWNLOADED || item.status == Download.State.ERROR
                items +=
                    MaterialMenuSheet.MenuSheetItem(
                        ITEM_DOWNLOAD,
                        if (notDownloaded) R.drawable.ic_file_download_24dp else R.drawable.ic_delete_24dp,
                        if (notDownloaded) R.string.download else R.string.remove_download,
                    )
            }
        }
        items +=
            listOf(
                MaterialMenuSheet.MenuSheetItem(
                    ITEM_PREVIOUS_READ,
                    if (descending) R.drawable.ic_eye_down_24dp else R.drawable.ic_eye_up_24dp,
                    R.string.mark_previous_as_read,
                    dividerAbove = items.isNotEmpty(),
                ),
                MaterialMenuSheet.MenuSheetItem(
                    ITEM_PREVIOUS_UNREAD,
                    if (descending) R.drawable.ic_eye_off_down_24dp else R.drawable.ic_eye_off_up_24dp,
                    R.string.mark_previous_as_unread,
                ),
                MaterialMenuSheet.MenuSheetItem(ITEM_RANGE_READ, R.drawable.ic_eye_range_24dp, R.string.mark_range_as_read),
                MaterialMenuSheet.MenuSheetItem(ITEM_RANGE_UNREAD, R.drawable.ic_eye_off_range_24dp, R.string.mark_range_as_unread),
            )
        var groupStart = true
        if (presenter.getChapterUrl(item.chapter) != null) {
            items +=
                MaterialMenuSheet.MenuSheetItem(
                    ITEM_WEBVIEW,
                    R.drawable.ic_open_in_webview_24dp,
                    R.string.open_in_webview,
                    dividerAbove = true,
                )
            groupStart = false
        }
        // KMK -->
        items +=
            MaterialMenuSheet.MenuSheetItem(
                ITEM_BOOKMARK_COLOR,
                R.drawable.ic_bookmark_24dp,
                R.string.bookmark_color,
                dividerAbove = groupStart,
            )
        items +=
            MaterialMenuSheet.MenuSheetItem(
                ITEM_HIDE,
                if (item.blacklisted) R.drawable.ic_eye_24dp else R.drawable.ic_eye_off_24dp,
                if (item.blacklisted) R.string.unhide_chapter else R.string.hide_chapter,
            )
        // KMK <--
        val details =
            listOfNotNull(
                item.date_upload.takeIf { it > 0 }?.let {
                    java.text.DateFormat
                        .getDateInstance(java.text.DateFormat.MEDIUM)
                        .format(java.util.Date(it))
                },
                item.scanlator?.takeIf { it.isNotBlank() }?.let { ChapterUtil.getScanlators(it).joinToString(", ") },
            ).joinToString(" • ")
        val lastRead =
            presenter.allHistory.find { it.chapter_id == item.id }?.let {
                activity.timeSpanFromNow(
                    R.string.read_,
                    it.last_read,
                )
            }
        val subtitle = listOfNotNull(details.takeIf { it.isNotBlank() }, lastRead).joinToString("\n").takeIf { it.isNotBlank() }
        val menuSheet =
            MaterialMenuSheet(activity, items, item.name, subtitle = subtitle, accent = themeColors.accent) { _, itemId ->
                when (itemId) {
                    ITEM_TOGGLE_READ -> toggleReadChapter(position)
                    ITEM_TOGGLE_BOOKMARK -> bookmarkChapter(position)
                    ITEM_DOWNLOAD -> downloadChapter(position)
                    ITEM_PREVIOUS_READ -> markPreviousAs(item, true)
                    ITEM_PREVIOUS_UNREAD -> markPreviousAs(item, false)
                    ITEM_RANGE_READ -> startReadRange(position, RangeMode.Read)
                    ITEM_RANGE_UNREAD -> startReadRange(position, RangeMode.Unread)
                    ITEM_WEBVIEW -> openChapterInWebView(item)
                    // KMK -->
                    ITEM_BOOKMARK_COLOR -> setBookmarkColor(item)
                    ITEM_HIDE -> presenter.setBlacklisted(listOf(item), !item.blacklisted)
                    // KMK <--
                }
                true
            }
        // 8SIX <--
        menuSheet.show()
    }

    override fun onActionStateChanged(
        viewHolder: RecyclerView.ViewHolder?,
        actionState: Int,
    ) {
        binding.swipeRefresh.isEnabled = actionState != ItemTouchHelper.ACTION_STATE_SWIPE
    }

    override fun onItemMove(
        fromPosition: Int,
        toPosition: Int,
    ) {
    }

    override fun shouldMoveItem(
        fromPosition: Int,
        toPosition: Int,
    ): Boolean = true
    //endregion

    fun dismissPopup(position: Int) {
        if (chapterPopupMenu != null && chapterPopupMenu?.first == position) {
            chapterPopupMenu?.second?.dismiss()
            chapterPopupMenu = null
        }
    }

    // KMK -->
    // 8SIX -->

    // 8SIX -->
    // Chapter and source actions for the sort and filter sheet (formerly overflow menu items)
    val canMigrate: Boolean
        get() =
            !presenter.isLockedFromSearch &&
                !presenter.manga.isLocal() &&
                !MergeManager().isMerged(presenter.manga) &&
                presenter.manga.favorite

    val canMerge: Boolean
        get() {
            val mergeManager = MergeManager()
            // 8SIX: novel sources do not merge with manga sources
            return !presenter.isLockedFromSearch &&
                presenter.manga.favorite &&
                !presenter.manga.isNovel &&
                (mergeManager.isMerged(presenter.manga) || mergeManager.canMerge(presenter.manga))
        }

    val isMerged: Boolean
        get() = !presenter.isLockedFromSearch && MergeManager().isMerged(presenter.manga)

    fun migrateManga() {
        if (isNotOnline()) return
        PreMigrationController.navigateToMigration(
            presenter.preferences.skipPreMigration().get(),
            router,
            listOf(manga!!.id!!),
        )
    }

    fun setSuggestionsEnabled(enabled: Boolean) {
        presenter.preferences.mangaSuggestions().set(if (enabled) 1 else 0)
        if (enabled) {
            loadSuggestions()
        } else {
            presenter.clearSuggestions()
            refreshSuggestions()
        }
    }
    // 8SIX <--

    /** Turns smart merge on or off for this manga only; "follow the global setting" is in the scanlators sheet. */
    fun toggleSmartMerge() {
        presenter.setSmartMergeMode(if (ChapterFilter.smartMergeEnabled(presenter.manga)) 2 else 1)
    }
    // 8SIX <--

    private fun showPreferredTracker() {
        val activity = activity ?: return
        val services = presenter.trackedMetadataServices()
        val labels =
            (
                listOf(
                    activity.getString(R.string.follow_global_tracker),
                ) + services.map { activity.getString(it.nameRes()) }
            ).toTypedArray()
        val checked = services.indexOfFirst { it.id == presenter.manga.preferred_tracker } + 1
        activity
            .coverAlertDialog(themeColors.accent)
            .setTitle(R.string.preferred_tracker)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                presenter.setPreferredTracker(if (which == 0) 0 else services[which - 1].id)
                dialog.dismiss()
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // 8SIX -->
    fun showScanlatorPriority() {
        val activity = activity as? androidx.activity.ComponentActivity ?: return
        val stats = ScanlatorCoverage.stats(presenter.allChapters.map { it.chapter })
        val order =
            ScanlatorCoverage.order(
                presenter.allChapterScanlators,
                ChapterUtil.getScanlators(presenter.manga.scanlator_priority),
                stats.mapValues { it.value.count },
            )
        ScanlatorsSheet.show(
            activity,
            accent = themeColors.accent,
            mergeMode = presenter.manga.smart_merge_mode,
            order = order,
            stats = stats,
            hidden =
                presenter.manga.filtered_scanlators
                    ?.let { ChapterUtil.getScanlators(it).toSet() }
                    .orEmpty(),
            onSave = { presenter.setScanlatorSettings(it) },
        )
    }
    // 8SIX <--

    private fun setBookmarkColor(item: ChapterItem) {
        val activity = activity ?: return
        BookmarkColorDialog.show(activity, item.bookmark_color) { color ->
            presenter.setBookmarkColor(listOf(item), color)
        }
    }
    // KMK <--

    private fun markPreviousAs(
        chapter: ChapterItem,
        read: Boolean,
    ) {
        val adapter = adapter ?: return
        val chapters = if (presenter.sortDescending()) adapter.items.reversed() else adapter.items
        val chapterPos = chapters.indexOf(chapter)
        if (chapterPos != -1) {
            if (read) {
                markAsRead(chapters.take(chapterPos))
            } else {
                markAsUnread(chapters.take(chapterPos))
            }
        }
    }

    fun bookmarkChapter(position: Int) {
        val item = adapter?.getItem(position) as? ChapterItem ?: return
        val bookmarked = item.bookmark
        bookmarkChapters(listOf(item), !bookmarked)
        snack?.dismiss()
        snack =
            view?.snack(
                if (bookmarked) {
                    R.string.removed_bookmark
                } else {
                    R.string.bookmarked
                },
                Snackbar.LENGTH_INDEFINITE,
            ) {
                setAction(R.string.undo) {
                    bookmarkChapters(listOf(item), bookmarked)
                }
            }
        (activity as? MainActivity)?.setUndoSnackBar(snack)
    }

    fun toggleReadChapter(position: Int) {
        val preferences = presenter.preferences
        val db = presenter.db
        val item = adapter?.getItem(position) as? ChapterItem ?: return
        val chapter = item.chapter
        val lastRead = chapter.last_page_read
        val pagesLeft = chapter.pages_left
        val read = item.chapter.read
        presenter.markChaptersRead(listOf(item), !read, false)
        snack?.dismiss()
        snack =
            view?.snack(
                if (read) {
                    R.string.marked_as_unread
                } else {
                    R.string.marked_as_read
                },
                Snackbar.LENGTH_INDEFINITE,
            ) {
                var undoing = false
                setAction(R.string.undo) {
                    presenter.markChaptersRead(listOf(item), read, true, lastRead, pagesLeft)
                    undoing = true
                }
                addCallback(
                    object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
                        override fun onDismissed(
                            transientBottomBar: Snackbar?,
                            event: Int,
                        ) {
                            super.onDismissed(transientBottomBar, event)
                            if (!undoing && !read) {
                                if (preferences.removeAfterMarkedAsRead()) {
                                    presenter.deleteChapters(listOf(item))
                                }
                                updateTrackChapterMarkedAsRead(db, preferences, chapter, manga?.id) {
                                    presenter.fetchTracks()
                                }
                            }
                        }
                    },
                )
            }
        (activity as? MainActivity)?.setUndoSnackBar(snack)
    }

    private fun bookmarkChapters(
        chapters: List<ChapterItem>,
        bookmarked: Boolean,
    ) {
        presenter.bookmarkChapters(chapters, bookmarked)
    }

    private fun markAsRead(chapters: List<ChapterItem>) {
        presenter.markChaptersRead(chapters, true)
    }

    private fun markAsUnread(chapters: List<ChapterItem>) {
        presenter.markChaptersRead(chapters, false)
    }

    // KMK -->

    /** Whether opening [chapter] restarts a manga whose visible chapters are all read. */
    private fun isRereadStart(chapter: Chapter): Boolean {
        val visible = presenter.chapters
        if (visible.isEmpty() || !visible.all { it.read }) return false
        return visible.minByOrNull { it.chapter_number }?.id == chapter.id
    }

    private fun openChapter(
        chapter: Chapter,
        sharedElement: View? = null,
    ) {
        val mode = presenter.preferences.autoReread().get()
        val activity = activity
        if (mode != 0 && activity != null && isRereadStart(chapter)) {
            val reset = {
                presenter.markChaptersRead(presenter.chapters, false)
                presenter.startRereadTracking()
                openChapterNow(chapter, sharedElement)
            }
            if (mode == 2) {
                reset()
            } else {
                activity
                    .coverAlertDialog(themeColors.accent)
                    .setMessage(R.string.auto_reread_prompt)
                    .setPositiveButton(R.string.mark_unread_and_read) { _, _ -> reset() }
                    .setNegativeButton(R.string.keep_read_state) { _, _ -> openChapterNow(chapter, sharedElement) }
                    .setOnCancelListener { }
                    .show()
            }
            return
        }
        openChapterNow(chapter, sharedElement)
    }
    // KMK <--

    private fun openChapterNow(
        chapter: Chapter,
        sharedElement: View? = null,
    ) {
        (activity as? AppCompatActivity)?.apply {
            if (sharedElement != null) {
                val (intent, bundle) =
                    ReaderActivity
                        .newIntentWithTransitionOptions(this, manga!!, chapter, sharedElement)
                val firstPos = (binding.recycler.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition()
                val lastPos = (binding.recycler.layoutManager as LinearLayoutManager).findLastVisibleItemPosition()
                val chapterRange =
                    if (firstPos > -1 && lastPos > -1) {
                        (firstPos..lastPos)
                            .mapNotNull {
                                (adapter?.getItem(it) as? ChapterItem)?.chapter?.id
                            }.toLongArray()
                    } else {
                        longArrayOf()
                    }
                returningFromReader = true
                intent.putExtra(ReaderActivity.VISIBLE_CHAPTERS, chapterRange)
                startActivity(intent, bundle)
            } else {
                startActivity(ReaderActivity.newIntent(this, manga!!, chapter))
            }
        }
    }

    //region action bar menu methods
    override fun onCreateOptionsMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        inflater.inflate(R.menu.manga_details, menu)
        colorToolbar(binding.recycler.canScrollVertically(-1))
        updateMenuVisibility(menu)
        menu.findItem(R.id.download_next).title =
            view?.resources?.getQuantityString(R.plurals.next_unread_chapters, 1, 1)
        menu.findItem(R.id.download_next_5).title =
            view?.resources?.getQuantityString(R.plurals.next_unread_chapters, 5, 5)

        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem.actionView as SearchView
        searchView.queryHint = resources?.getString(R.string.search_chapters)
        if (query.isNotEmpty() && (!searchItem.isActionViewExpanded || searchView.query != query)) {
            searchItem.expandActionView()
            setSearchViewListener(searchView)
            searchView.setQuery(query, true)
            searchView.clearFocus()
        } else {
            setSearchViewListener(searchView)
        }

        searchItem.fixExpand(onExpand = { invalidateMenuOnExpand() })
    }

    private fun setSearchViewListener(searchView: SearchView?) {
        setOnQueryTextChangeListener(searchView) {
            query = it ?: ""
            if (!isTablet) {
                if (query.isNotEmpty()) {
                    getHeader()?.collapse()
                } else {
                    getHeader()?.expand()
                }
            }

            adapter?.setFilter(query)
            adapter?.performFilter()
            true
        }
    }

    private fun updateMenuVisibility(menu: Menu?) {
        menu ?: return
        val editItem = menu.findItem(R.id.action_edit)
        editItem?.isVisible = presenter.manga.favorite && !presenter.isLockedFromSearch
        menu.findItem(R.id.action_download)?.isVisible = !presenter.isLockedFromSearch &&
            !presenter.manga.isLocal()
        menu.findItem(R.id.action_mark_all_as_read)?.isVisible =
            presenter.getNextUnreadChapter() != null &&
            !presenter.isLockedFromSearch
        menu.findItem(R.id.action_mark_all_as_unread)?.isVisible =
            presenter.anyRead() &&
            !presenter.isLockedFromSearch
        menu.findItem(R.id.action_remove_downloads)?.isVisible =
            presenter.hasDownloads() &&
            !presenter.isLockedFromSearch &&
            !presenter.manga.isLocal()
        menu.findItem(R.id.action_read_as)?.apply {
            isVisible =
                presenter.manga.isLocal() &&
                presenter.manga.favorite &&
                presenter.allChapters.any { it.url.contains(".epub", true) }
            setTitle(if (presenter.manga.isNovel) R.string.read_as_comic else R.string.read_as_book)
        }
        menu.findItem(R.id.action_export_epub)?.isVisible =
            presenter.manga.isNovel &&
            presenter.hasDownloads() &&
            !presenter.isLockedFromSearch
        menu.findItem(R.id.remove_non_bookmarked)?.isVisible =
            presenter.hasBookmark() &&
            !presenter.isLockedFromSearch
        menu.findItem(R.id.action_sync_details)?.isVisible = !presenter.isLockedFromSearch &&
            presenter.manga.favorite &&
            presenter.canSyncMetadata()
        // KMK -->
        menu.findItem(R.id.action_preferred_tracker)?.isVisible =
            !presenter.isLockedFromSearch &&
            presenter.trackedMetadataServices().size > 1
        menu.findItem(R.id.action_edit_trackers)?.isVisible =
            !presenter.isLockedFromSearch &&
            presenter.trackList.any { it.track != null }
        // KMK <--
        // 8SIX -->
        // Nothing to refresh until a tracker is linked
        menu.findItem(R.id.action_refresh_tracking)?.isVisible = presenter.trackList.any { it.track != null }
        listOf(R.id.action_tracking_options).forEach { id ->
            menu.findItem(id)?.let { group -> group.isVisible = group.subMenu?.hasVisibleItems() == true }
        }
        // 8SIX <--
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_edit -> openEditMangaDialog()
            // KMK -->
            R.id.action_edit_trackers -> showUnifiedTrackerEditor()
            R.id.action_preferred_tracker -> showPreferredTracker()
            // KMK <--
            R.id.action_open_in_web_view -> openInWebView()
            R.id.action_refresh_tracking -> presenter.refreshTracking(true)
            R.id.action_sync_details -> syncDetailsFromTrackers()
            R.id.action_mark_all_as_read -> {
                activity!!
                    .coverAlertDialog(themeColors.accent)
                    .setMessage(R.string.mark_all_chapters_as_read)
                    .setPositiveButton(R.string.mark_as_read) { _, _ ->
                        markAsRead(presenter.chapters)
                    }.setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
            R.id.remove_all, R.id.remove_read, R.id.remove_non_bookmarked, R.id.remove_custom -> massDeleteChapters(item.itemId)
            R.id.action_export_epub -> chooseEpubChapters()
            R.id.action_read_as -> presenter.switchLocalContentType()
            R.id.action_mark_all_as_unread -> {
                activity!!
                    .coverAlertDialog(themeColors.accent)
                    .setMessage(R.string.mark_all_chapters_as_unread)
                    .setPositiveButton(R.string.mark_as_unread) { _, _ ->
                        markAsUnread(presenter.chapters)
                    }.setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
            R.id.download_next, R.id.download_next_5, R.id.download_custom, R.id.download_unread, R.id.download_all ->
                downloadChapters(
                    item.itemId,
                )
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }
    //endregion

    fun saveCover() {
        if (presenter.saveCover()) {
            activity?.toast(R.string.cover_saved)
        } else {
            activity?.toast(R.string.error_saving_cover)
        }
    }

    fun shareCover() {
        val cover = presenter.shareCover()
        if (cover != null) {
            val stream = cover.getUriCompat(activity!!)
            val intent =
                Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_STREAM, stream)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                    clipData = ClipData.newRawUri(null, stream)
                    type = "image/*"
                }
            startActivity(Intent.createChooser(intent, activity?.getString(R.string.share)))
        } else {
            activity?.toast(R.string.error_sharing_cover)
        }
    }

    override fun prepareToShareManga() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            presenter.shareManga()
        } else {
            shareManga()
        }
    }

    fun shareManga(cover: File? = null) {
        val context = view?.context ?: return

        val source = presenter.source as? HttpSource ?: return
        val stream = cover?.getUriCompat(context)
        try {
            val url = source.getMangaUrl(presenter.manga)
            val intent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/*"
                    putExtra(Intent.EXTRA_TEXT, url)
                    putExtra(Intent.EXTRA_TITLE, presenter.manga.title)
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    if (stream != null) {
                        clipData = ClipData.newRawUri(null, stream)
                    }
                }
            startActivity(
                Intent.createChooser(intent, context.getString(R.string.share)).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && stream != null) {
                        val shareCoverIntent =
                            Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_STREAM, stream)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                                clipData = ClipData.newRawUri(null, stream)
                                type = "image/*"
                            }
                        val pendingIntent =
                            PendingIntent.getActivity(
                                context,
                                manga?.id?.hashCode() ?: 0,
                                Intent.createChooser(shareCoverIntent, context.getString(R.string.share)),
                                PendingIntent.FLAG_IMMUTABLE,
                                activityOptionsBackgroundOptions(false)?.toBundle(),
                            )
                        val action =
                            ChooserAction
                                .Builder(
                                    Icon.createWithResource(context, R.drawable.ic_photo_24dp),
                                    context.getString(R.string.share_cover),
                                    pendingIntent,
                                ).build()
                        putExtra(Intent.EXTRA_CHOOSER_CUSTOM_ACTIONS, arrayOf(action))
                    }
                },
            )
        } catch (e: Exception) {
            context.toast(e.message)
        }
    }

    override fun openInWebView() {
        if (isNotOnline()) return
        val source = presenter.source as? HttpSource ?: return
        val url =
            try {
                source.getMangaUrl(presenter.manga)
            } catch (_: Exception) {
                return
            }

        val activity = activity ?: return
        val intent =
            WebViewActivity.newIntent(
                activity.applicationContext,
                url,
                source.id,
                presenter.manga
                    .title,
            )
        startActivity(intent)
    }

    fun openChapterInWebView(item: ChapterItem) {
        if (isNotOnline()) return
        val source = presenter.source as? HttpSource ?: return
        val url = presenter.getChapterUrl(item.chapter) ?: return

        val activity = activity ?: return
        val intent =
            WebViewActivity.newIntent(
                activity.applicationContext,
                url,
                source.id,
                presenter.manga
                    .title,
            )
        startActivity(intent)
    }

    private fun massDeleteChapters(choice: Int) {
        val chaptersToDelete =
            when (choice) {
                R.id.remove_all -> presenter.allChapters
                R.id.remove_non_bookmarked -> presenter.allChapters.filter { !it.bookmark }
                R.id.remove_read -> presenter.allChapters.filter { it.read }
                R.id.remove_custom -> {
                    createActionModeIfNeeded()
                    rangeMode = RangeMode.RemoveDownload
                    return
                }
                else -> emptyList()
            }.filter { it.isDownloaded }
        if (chaptersToDelete.isNotEmpty() || choice == R.id.remove_all) {
            massDeleteChapters(chaptersToDelete, choice == R.id.remove_all)
        } else {
            snack?.dismiss()
            snack = view?.snack(R.string.no_chapters_to_delete)
        }
    }

    private fun massDeleteChapters(
        chapters: List<ChapterItem>,
        isEverything: Boolean,
    ) {
        val context = view?.context ?: return
        context
            .coverAlertDialog(themeColors.accent)
            .setMessage(
                if (isEverything) {
                    context.getString(R.string.remove_all_downloads)
                } else {
                    context.resources.getQuantityString(
                        R.plurals.remove_n_chapters,
                        chapters.size,
                        chapters.size,
                    )
                },
            ).setPositiveButton(R.string.remove) { _, _ ->
                presenter.deleteChapters(chapters, isEverything = isEverything)
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun updateToolbarTitleAlpha(
        @FloatRange(from = 0.0, to = 1.0) alpha: Float? = null,
        isScrollingDown: Boolean = false,
    ) {
        if ((!isControllerVisible && alpha == null) || isScrollingDown) return
        val scrolledList = binding.recycler
        val toolbarTextView = activityBinding?.toolbar?.toolbarTitle ?: return
        val tbAlpha =
            when {
                isTablet -> 0f
                // Specific alpha provided
                alpha != null -> alpha

                // First item isn't in view, full opacity
                ((scrolledList.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition() > 0) -> 1f
                ((scrolledList.layoutManager as LinearLayoutManager).findFirstCompletelyVisibleItemPosition() == 0) -> 0f

                // Based on scroll amount when first item is in view
                else ->
                    (scrolledList.computeVerticalScrollOffset() - (20.dpToPx))
                        .coerceIn(0, 255) / 255f
            }
        toolbarTextView.setTextColorAlpha((tbAlpha * 255).roundToInt())
    }

    private fun downloadChapters(choice: Int) {
        val chaptersToDownload =
            when (choice) {
                R.id.download_next -> presenter.getUnreadChaptersSorted().take(1)
                R.id.download_next_5 -> presenter.getUnreadChaptersSorted().take(5)
                R.id.download_custom -> {
                    createActionModeIfNeeded()
                    rangeMode = RangeMode.Download
                    return
                }
                R.id.download_unread -> presenter.chapters.filter { !it.read }
                R.id.download_all -> presenter.chapters
                else -> emptyList()
            }
        if (chaptersToDownload.isNotEmpty()) {
            downloadChapters(chaptersToDownload)
        }
    }

    private fun isLocked(): Boolean {
        if (presenter.isLockedFromSearch) {
            return SecureActivityDelegate.shouldBeLocked()
        }
        return false
    }

    private fun needsToBeUnlocked(): Boolean {
        if (presenter.isLockedFromSearch) {
            SecureActivityDelegate.promptLockIfNeeded(activity)
            return SecureActivityDelegate.shouldBeLocked()
        }
        return false
    }

    //region Interface methods
    override fun themeColors(): MangaDetailsColors = themeColors

    override fun topCoverHeight(): Int = headerHeight

    override fun startDownloadNow(position: Int) {
        val chapter = (adapter?.getItem(position) as? ChapterItem) ?: return
        presenter.startDownloadingNow(chapter)
    }

    // In case the recycler is at the bottom and collapsing the header makes it unscrollable
    override fun updateScroll() {
        updateToolbarTitleAlpha()
        if (!binding.recycler.canScrollVertically(-1)) {
            getHeader()?.binding?.backdrop?.translationY = 0f
            activityBinding?.appBar?.y = 0f
            colorToolbar(isColor = false, animate = false)
        }
    }

    private fun downloadChapters(chapters: List<ChapterItem>) {
        val view = view ?: return
        presenter.downloadChapters(chapters)
        val text =
            view.context.getString(
                R.string.add_x_to_library,
                presenter.manga.seriesType(view.context).lowercase(Locale.ROOT),
            )
        if (!presenter.manga.favorite &&
            (
                snack == null ||
                    snack?.getText() != text
            )
        ) {
            snack =
                view.snack(text, Snackbar.LENGTH_INDEFINITE) {
                    setAction(R.string.add) {
                        if (!presenter.manga.favorite) {
                            toggleMangaFavorite()
                        }
                    }
                    addCallback(
                        object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
                            override fun onDismissed(
                                transientBottomBar: Snackbar?,
                                event: Int,
                            ) {
                                super.onDismissed(transientBottomBar, event)
                                if (snack == transientBottomBar) snack = null
                            }
                        },
                    )
                }
            (activity as? MainActivity)?.setUndoSnackBar(snack)
        }
    }

    override fun startDownloadRange(position: Int) {
        createActionModeIfNeeded()
        val chapterItem = (adapter?.getItem(position) as? ChapterItem) ?: return
        rangeMode =
            if (chapterItem.status in listOf(Download.State.NOT_DOWNLOADED, Download.State.ERROR)) {
                RangeMode.Download
            } else {
                RangeMode.RemoveDownload
            }
        onItemClick(null, position)
    }

    private fun startReadRange(
        position: Int,
        mode: RangeMode,
    ) {
        createActionModeIfNeeded()
        rangeMode = mode
        onItemClick(null, position)
    }

    // 8SIX -->
    private var readingFabWanted = false
    private var readingFabHeld = false

    override fun updateReadingFab(
        text: String,
        resume: Boolean,
        show: Boolean,
    ) {
        val fab = binding.readFab
        if (fab.text != text) fab.text = text
        fab.setIconResource(if (resume) R.drawable.ic_history_24dp else R.drawable.ic_play_arrow_24dp)
        readingFabWanted = show
        fab.isVisible = readingFabWanted && !readingFabHeld && !isTablet
    }

    override fun holdReadingFab(hold: Boolean) {
        readingFabHeld = hold
        binding.readFab.isVisible = readingFabWanted && !readingFabHeld && !isTablet
    }

    override fun tintReadingFab(
        background: android.content.res.ColorStateList,
        content: android.content.res.ColorStateList,
    ) {
        binding.readFab.backgroundTintList = background
        binding.readFab.setTextColor(content)
        binding.readFab.iconTint = content
    }
    // 8SIX <--

    override fun readNextChapter(readingButton: View) {
        if (activity is SearchActivity && presenter.isLockedFromSearch) {
            SecureActivityDelegate.promptLockIfNeeded(activity)
            return
        }
        val item = presenter.getNextUnreadChapter()
        if (item != null) {
            openChapter(item.chapter, readingButton)
        } else if (snack == null ||
            snack?.getText() != view?.context?.getString(R.string.next_chapter_not_found)
        ) {
            snack =
                view?.snack(R.string.next_chapter_not_found, Snackbar.LENGTH_LONG) {
                    addCallback(
                        object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
                            override fun onDismissed(
                                transientBottomBar: Snackbar?,
                                event: Int,
                            ) {
                                super.onDismissed(transientBottomBar, event)
                                if (snack == transientBottomBar) snack = null
                            }
                        },
                    )
                }
        }
    }

    override fun downloadChapter(position: Int) {
        val view = view ?: return
        val chapter = (adapter?.getItem(position) as? ChapterItem) ?: return
        if (actionMode != null) {
            onItemClick(null, position)
            return
        }
        if (chapter.status != Download.State.NOT_DOWNLOADED && chapter.status != Download.State.ERROR) {
            presenter.deleteChapter(chapter)
        } else {
            if (chapter.status == Download.State.ERROR) {
                DownloadJob.start(view.context)
            } else {
                downloadChapters(listOf(chapter))
            }
        }
    }

    fun localSearch(
        text: String,
        isTag: Boolean,
    ) {
        router.pushController(
            FilteredLibraryController(
                text,
                queryText = text.takeIf { !isTag },
                filterTags = arrayOf(text).takeIf { isTag } ?: emptyArray(),
            ).withFadeTransaction(),
        )
    }

    fun localSearch(tags: List<String>) {
        router.pushController(
            FilteredLibraryController(
                tags.joinToString(", "),
                filterTags = tags.toTypedArray(),
            ).withFadeTransaction(),
        )
    }

    fun sourceSearch(text: String) = sourceSearch(listOf(text))

    fun sourceSearch(tags: List<String>) {
        when (val previousController = previousController) {
            is BrowseSourceController -> {
                if (presenter.source is CatalogueSource && presenter.source.id != MERGED_SOURCE_ID) {
                    router.getOnBackPressedDispatcher()?.onBackPressed()
                    previousController.searchGenres(tags)
                }
            }
            else -> {
                if (presenter.source is CatalogueSource && presenter.source.id != MERGED_SOURCE_ID) {
                    val controller = BrowseSourceController(presenter.source)
                    router.pushController(controller.withFadeTransaction())
                    controller.searchGenres(tags)
                }
            }
        }
    }

    // KMK -->
    private fun showUnifiedTrackerEditor() {
        val activity = activity as? androidx.activity.ComponentActivity ?: return
        if (isNotOnline()) return
        eu.kanade.tachiyomi.ui.manga.track.UnifiedTrackerSheet.show(
            activity,
            presenter.trackList,
            onStatus = { item, index -> presenter.setStatus(item, index) },
            onProgress = { item, chapter -> presenter.setLastChapterRead(item, chapter) },
            onScore = { item, index -> presenter.setScore(item, index) },
            // 8SIX -->
            accent = themeColors.accent,
            // 8SIX <--
        )
    }

    fun loadSuggestions() {
        val context = activity ?: return
        // 8SIX -->
        // Cached suggestions show even when searching isn't allowed right now
        val suggestionsMode = presenter.preferences.mangaSuggestions().get()
        // The related manga row only asks the trackers, a request or two: it follows the Wi-Fi rule but not "never"
        presenter.loadRelations(if (suggestionsMode == 1) context.isConnectedToWifi() else context.isOnline())
        val allowNetwork =
            when (suggestionsMode) {
                0 -> return
                1 -> context.isConnectedToWifi()
                else -> context.isOnline()
            }
        presenter.loadSuggestions(allowNetwork)
        // 8SIX <--
    }

    // 8SIX -->
    // Suggestions are global search cards: a tap opens the manga, a long press too (no library popup here)
    override fun onMangaClick(manga: Manga) {
        // A tracker's recommendation is in no source: look for it in all of them
        if (manga.source == MangaDetailsPresenter.TRACKER_SUGGESTION_SOURCE) {
            globalSearch(manga.title)
            return
        }
        router.pushController(MangaDetailsController(manga, true).withFadeTransaction())
    }

    override fun onMangaLongClick(
        position: Int,
        adapter: eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchCardAdapter,
    ) {
        adapter.getItem(position)?.manga?.let { onMangaClick(it) }
    }

    /** Every related manga, a row for the source's results and one per tracker's recommendations, like global search. */
    override fun showSuggestions() {
        router.pushController(SuggestionsController(presenter.manga.id ?: return, presenter.manga.title).withFadeTransaction())
    }
    // 8SIX <--
    // KMK <--

    override fun globalSearch(text: String) {
        if (isNotOnline()) return
        router.pushController(GlobalSearchController(text).withFadeTransaction())
    }

    override fun onTagClicked(tag: String) {
        finishFloatingActionMode()
        if (presenter.source is CatalogueSource && presenter.source.id != MERGED_SOURCE_ID) {
            sourceSearch(tag)
        } else {
            localSearch(tag, isTag = true)
        }
    }

    override fun onTagLongClicked(tag: String) {
        finishFloatingActionMode()
        globalSearch(tag)
    }

    override fun showFloatingActionMode(
        view: TextView,
        content: String?,
        isTag: Boolean,
    ) {
        finishFloatingActionMode()
        val previousController = previousController
        val hasDifferentAuthors =
            view.id == R.id.manga_author &&
                manga?.hasSameAuthorAndArtist == false &&
                manga?.author != null
        val isInSource =
            !isTag &&
                previousController !is LibraryController &&
                previousController !is RecentsController
        if (!hasDifferentAuthors && isInSource) {
            globalSearch(content ?: view.text.toString())
            return
        }
        val actionModeCallback =
            if (content != null) {
                FloatingMangaDetailsActionModeCallback(
                    content,
                    showCopy = view is Chip,
                    searchSource = isTag,
                )
            } else {
                FloatingMangaDetailsActionModeCallback(view, isTag = isTag)
            }
        if (hasDifferentAuthors) {
            actionModeCallback.authorText = manga?.author
            actionModeCallback.artistText = manga?.artist
            if (isInSource) {
                actionModeCallback.isGlobalSearch = true
            }
        }
        if (view is Chip) {
            view.isActivated = true
        }
        floatingActionMode =
            view.startActionMode(actionModeCallback, android.view.ActionMode.TYPE_FLOATING)
    }

    fun showFloatingActionModeForAllTags() {
        val chipGroup = getHeader()?.binding?.mangaGenresTags ?: return
        finishFloatingActionMode()
        val actionModeCallback = FloatingMangaDetailsAllActionModeCallback(chipGroup)
        val chips = chipGroup.children.mapNotNull { it as? Chip }
        chips.forEach {
            it.isActivated = true
        }
        floatingActionMode =
            chipGroup.startActionMode(actionModeCallback, android.view.ActionMode.TYPE_FLOATING)
    }

    override fun customActionMode(view: TextView): android.view.ActionMode.Callback =
        FloatingMangaDetailsActionModeCallback(view, false, closeMode = false)

    override fun showChapterFilter() {
        ChaptersSortBottomSheet(this).show()
    }

    override fun favoriteManga(longPress: Boolean) {
        if (needsToBeUnlocked()) return
        val manga = presenter.manga
        if (longPress) {
            // The bottom sheet doesn't steal the ongoing touch stream from the button, so
            // block the drag-to-open popup listener for the rest of this gesture to keep it
            // from opening (and firing a menu action) underneath the sheet.
            blockFavoriteButtonDrag = true
            showCategoriesSheet()
        } else if (!manga.favorite) {
            toggleMangaFavorite()
        } else {
            val categories = presenter.getCategories()
            val favButton = getHeader()?.binding?.favoriteButton ?: return
            val popup = makeFavPopup(favButton, categories)
            popup?.show()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun setFavButtonPopup(popupView: View) {
        if (presenter.isLockedFromSearch) {
            popupView.setOnTouchListener(null)
            return
        }
        val manga = presenter.manga
        if (!manga.favorite) {
            popupView.setOnTouchListener(null)
            return
        }
        val popup = makeFavPopup(popupView, presenter.getCategories())
        val dragToOpenListener = popup?.dragToOpenListener
        popupView.setOnTouchListener { v, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                blockFavoriteButtonDrag = false
            }
            if (blockFavoriteButtonDrag) {
                false
            } else {
                dragToOpenListener?.onTouch(v, event) ?: false
            }
        }
    }

    private fun makeFavPopup(
        popupView: View,
        categories: List<Category>,
    ): PopupMenu? {
        val view = view ?: return null
        val popup = PopupMenu(view.context, popupView)
        popup.menu.add(0, 1, 0, R.string.remove_from_library)
        if (categories.isNotEmpty()) {
            popup.menu.add(0, 0, 1, R.string.edit_categories)
        }

        // Set a listener so we are notified if a menu item is clicked
        popup.setOnMenuItemClickListener { menuItem ->
            if (menuItem.itemId == 0) {
                showCategoriesSheet()
            } else {
                toggleMangaFavorite()
            }
            true
        }
        return popup
    }

    private fun showCategoriesSheet() {
        val adding = !presenter.manga.favorite
        presenter.manga.moveCategories(presenter.db, activity!!, adding) {
            updateHeader()
            if (adding) {
                showAddedSnack()
            }
        }
    }

    private fun toggleMangaFavorite() {
        val view = view ?: return
        val activity = activity ?: return
        snack?.dismiss()
        snack =
            presenter.manga.addOrRemoveToFavorites(
                presenter.db,
                presenter.preferences,
                view,
                activity,
                presenter.sourceManager,
                this,
                onMangaAdded = { migrationInfo ->
                    if (migrationInfo != null) {
                        presenter.fetchChapters(andTracking = true)
                    }
                    updateHeader()
                    showAddedSnack()
                },
                onMangaMoved = {
                    updateHeader()
                    presenter.fetchChapters(andTracking = true)
                },
                onMangaDeleted = { presenter.confirmDeletion() },
            )
        if (snack?.duration == Snackbar.LENGTH_INDEFINITE) {
            val favButton = getHeader()?.binding?.favoriteButton
            (activity as? MainActivity)?.setUndoSnackBar(snack, favButton)
        }
    }

    private fun showAddedSnack() {
        val view = view ?: return
        snack?.dismiss()
        snack = view.snack(view.context.getString(R.string.added_to_library))
    }

    override fun mangaPresenter(): MangaDetailsPresenter = presenter

    /**
     * Copies a string to clipboard
     *
     * @param content the actual text to copy to the board
     * @param label Label to show to the user describing the content
     */
    override fun copyContentToClipboard(
        content: String,
        label: Int,
        useToast: Boolean,
    ) {
        val view = view ?: return
        val contentType = if (label != 0) view.context.getString(label) else null
        copyContentToClipboard(content, contentType, useToast)
    }

    /**
     * Copies a string to clipboard
     *
     * @param content the actual text to copy to the board
     * @param label Label to show to the user describing the content
     */
    override fun copyContentToClipboard(
        content: String,
        label: String?,
        useToast: Boolean,
    ) {
        snack = copyToClipboard(content, label, useToast)
    }

    override fun showTrackingSheet() {
        if (needsToBeUnlocked()) return
        trackingBottomSheet =
            TrackingBottomSheet(this)
        trackingBottomSheet?.show()
    }
    //endregion

    //region Tracking methods
    fun refreshTracking(trackings: List<TrackItem>) {
        trackingBottomSheet?.onNextTrackersUpdate(trackings)
    }

    fun onTrackSearchResults(results: List<TrackSearch>) {
        trackingBottomSheet?.onSearchResults(results)
    }

    fun refreshTracker() {
        getHeader()?.updateTracking()
    }

    // 8SIX -->
    fun refreshSuggestions() {
        getHeader()?.bindSuggestions()
    }
    // 8SIX <--

    fun trackRefreshDone() {
        trackingBottomSheet?.onRefreshDone()
    }

    fun trackRefreshError(error: Exception) {
        Timber.e(error)
        trackingBottomSheet?.onRefreshError(error)
    }

    fun trackSearchError(error: Exception) {
        trackingBottomSheet?.onSearchResultsError(error)
    }
    //endregion

    //region Action mode methods
    private fun createActionModeIfNeeded() {
        if (actionMode == null) {
            actionMode = (activity as AppCompatActivity).startSupportActionMode(this)
            val view = activity?.window?.currentFocus ?: return
            val imm =
                activity?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    ?: return
            imm.hideSoftInputFromWindow(view.windowToken, 0)
            if (adapter?.mode != SelectableAdapter.Mode.MULTI) {
                adapter?.mode = SelectableAdapter.Mode.MULTI
            }
        }
    }

    /**
     * Destroys the action mode.
     */
    private fun destroyActionModeIfNeeded() {
        actionMode?.finish()
    }

    override fun onActionItemClicked(
        mode: ActionMode?,
        item: MenuItem?,
    ): Boolean = true

    override fun onCreateActionMode(
        mode: ActionMode?,
        menu: Menu?,
    ): Boolean = true

    override fun onPrepareActionMode(
        mode: ActionMode?,
        menu: Menu?,
    ): Boolean {
        mode?.title =
            view?.context?.getString(
                if (startingRangeChapterPos == null) {
                    R.string.select_starting_chapter
                } else {
                    R.string.select_ending_chapter
                },
            )
        return false
    }

    override fun onDestroyActionMode(mode: ActionMode?) {
        actionMode = null
        setStatusBarAndToolbar()
        if (startingRangeChapterPos != null && rangeMode == RangeMode.Download) {
            val item = adapter?.getItem(startingRangeChapterPos!!) as? ChapterItem
            (binding.recycler.findViewHolderForAdapterPosition(startingRangeChapterPos!!) as? ChapterHolder)?.notifyStatus(
                item?.status ?: Download.State.NOT_DOWNLOADED,
                false,
                0,
            )
        }
        rangeMode = null
        startingRangeChapterPos = null
        adapter?.mode = SelectableAdapter.Mode.IDLE
        adapter?.clearSelection()
        return
    }
    //endregion

    fun changeCover() {
        if (manga?.favorite == true) {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"
            startActivityForResult(
                Intent.createChooser(
                    intent,
                    resources?.getString(R.string.select_cover_image),
                ),
                101,
            )
        } else {
            activity?.toast(R.string.must_be_in_library_to_edit)
        }
    }

    private fun syncDetailsFromTrackers() {
        if (isNotOnline()) return
        val activity = activity ?: return
        val progress =
            activity
                .coverAlertDialog(themeColors.accent)
                .setMessage(R.string.syncing_details)
                .setCancelable(false)
                .show()
        viewScope.launch {
            var warnings = emptyList<String>()
            val changed = withContext(Dispatchers.IO) { presenter.syncMetadataNow { warnings = it } }
            progress.dismiss()
            when {
                changed == null ->
                    activity.toast(
                        activity.getString(R.string.details_sync_failed_, warnings.joinToString()),
                        Toast.LENGTH_LONG,
                    )
                changed.isEmpty() -> activity.toast(R.string.details_up_to_date)
                else -> {
                    presenter.refreshMangaFromDb()
                    activity.toast(
                        activity.getString(R.string.details_synced_, changed.joinToString { activity.getString(it.labelRes()) }),
                        Toast.LENGTH_LONG,
                    )
                }
            }
            if (changed != null && changed.isNotEmpty() && warnings.isNotEmpty()) {
                activity.toast(activity.getString(R.string.tracker_metadata_warning, warnings.joinToString()), Toast.LENGTH_LONG)
            }
        }
    }

    private fun TrackMangaMetadata.Field.labelRes() =
        when (this) {
            TrackMangaMetadata.Field.TITLE -> R.string.title
            TrackMangaMetadata.Field.AUTHORS -> R.string.author
            TrackMangaMetadata.Field.ARTISTS -> R.string.artist
            TrackMangaMetadata.Field.DESCRIPTION -> R.string.description
            TrackMangaMetadata.Field.COVER -> R.string.cover
            TrackMangaMetadata.Field.TAGS -> R.string.tags
            TrackMangaMetadata.Field.STATUS -> R.string.status
        }

    //region merging
    fun startMerge() {
        if (isNotOnline()) return
        val controller = MergeSearchController(presenter.manga)
        controller.targetController = this
        router.pushController(controller.withFadeTransaction())
    }

    /** Called by [MergeSearchController] when a series to merge with was picked. */
    fun onMergePicked(picked: Manga) {
        val base = presenter.manga
        val mergeManager = MergeManager()
        if (!mergeManager.canMerge(picked) || picked.id == base.id) {
            activity?.toast(R.string.merge_cant_pick)
            return
        }
        runMergeTask {
            val merged = mergeManager.merge(base, picked)
            mergeManager.refresh(merged)
            merged
        }
    }

    /**
     * Runs [task], which returns the merged manga, in the background with a progress dialog. If it's another manga than
     * the one shown, its details replace this screen.
     */
    private fun runMergeTask(task: suspend () -> Manga) {
        val activity = activity ?: return
        val progress =
            activity
                .coverAlertDialog(themeColors.accent)
                .setMessage(R.string.merging)
                .setCancelable(false)
                .show()
        viewScope.launch {
            try {
                val merged = withContext(Dispatchers.IO) { task() }
                progress.dismiss()
                if (merged.id != presenter.manga.id) {
                    router.replaceTopController(MangaDetailsController(merged).withFadeTransaction())
                } else {
                    presenter.refreshMangaFromDb()
                    presenter.fetchChapters()
                    updateHeader()
                }
            } catch (e: Exception) {
                progress.dismiss()
                Timber.e(e)
                activity.toast(activity.getString(R.string.merge_failed_, e.message.orEmpty()), Toast.LENGTH_LONG)
                // The merge itself is kept, only fetching the chapters failed
                presenter.refreshMangaFromDb()
                presenter.fetchChapters()
            }
        }
    }

    fun showMergedSourcesDialog() {
        val activity = activity ?: return
        val mergeManager = MergeManager()
        val members = mergeManager.getMembers(presenter.manga)
        val sourceManager: SourceManager = Injekt.get()
        val items =
            members
                .mapIndexed { index, (reference, member) ->
                    val markers =
                        listOfNotNull(
                            activity.getString(R.string.merge_marker_details).takeIf { reference.isInfoManga },
                            activity.getString(R.string.merge_marker_no_updates).takeUnless { reference.getChapterUpdates },
                        )
                    "${index + 1}. ${sourceManager.getOrStub(member.source).name} - ${member.originalTitle}" +
                        if (markers.isEmpty()) "" else " (${markers.joinToString()})"
                }.toTypedArray()

        activity
            .coverAlertDialog(themeColors.accent)
            .setTitle(R.string.merged_sources)
            .setItems(items) { _, index -> showMergedSourceOptions(members, index) }
            .setPositiveButton(R.string.merge_add_source) { _, _ -> startMerge() }
            .setNeutralButton(R.string.unmerge) { _, _ -> confirmUnmerge() }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun showMergedSourceOptions(
        members: List<Pair<MergedMangaReference, Manga>>,
        index: Int,
    ) {
        val activity = activity ?: return
        val (reference, member) = members[index]
        val mergeManager = MergeManager()
        val merged = presenter.manga

        val options = mutableListOf<Pair<Int, () -> Unit>>()
        if (index > 0) options += R.string.merge_move_up to { mergeManager.moveMember(merged, member, up = true) }
        if (index < members.lastIndex) options += R.string.merge_move_down to { mergeManager.moveMember(merged, member, up = false) }
        if (!reference.isInfoManga) options += R.string.merge_use_for_details to { mergeManager.setInfoManga(merged, member) }
        options +=
            (if (reference.getChapterUpdates) R.string.merge_updates_off else R.string.merge_updates_on) to {
                mergeManager.setGetChapterUpdates(merged, member, !reference.getChapterUpdates)
            }
        if (members.size > 1) options += R.string.merge_remove_source to { mergeManager.removeMember(merged, member) }

        activity
            .coverAlertDialog(themeColors.accent)
            .setTitle("${Injekt.get<SourceManager>().getOrStub(member.source).name} - ${member.originalTitle}")
            .setItems(options.map { activity.getString(it.first) }.toTypedArray()) { _, which ->
                runMergeTask {
                    options[which].second()
                    mergeManager.refresh(merged)
                    merged
                }
            }.setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmUnmerge() {
        val activity = activity ?: return
        val members = MergeManager().getMembers(presenter.manga)
        val primary = (members.firstOrNull { it.first.isInfoManga } ?: members.firstOrNull())?.second ?: return
        activity
            .coverAlertDialog(themeColors.accent)
            .setMessage(activity.getString(R.string.unmerge_confirm_, primary.originalTitle))
            .setPositiveButton(R.string.unmerge) { _, _ ->
                viewScope.launch {
                    try {
                        val restored = withContext(Dispatchers.IO) { MergeManager().unmerge(presenter.manga) }
                        router.replaceTopController(MangaDetailsController(restored).withFadeTransaction())
                    } catch (e: Exception) {
                        Timber.e(e)
                        activity.toast(e.message.orEmpty(), Toast.LENGTH_LONG)
                    }
                }
            }.setNegativeButton(R.string.cancel, null)
            .show()
    }
    //endregion

    private fun openEditMangaDialog(): EditMangaDialog {
        val dialog =
            EditMangaDialog(
                this,
                presenter.manga,
            )
        editMangaDialog = dialog
        dialog.showDialog(router)
        return dialog
    }

    fun openEditMangaDialogAndPickCover() {
        openEditMangaDialog()
        changeCover()
    }

    fun openEditMangaDialogWithCover(uri: Uri) {
        val dialog = openEditMangaDialog()
        dialog.updateCover(uri)
    }

    override fun showCoverContextMenu(view: View) {
        finishFloatingActionMode()
        floatingActionMode =
            view.startActionMode(
                object : android.view.ActionMode.Callback {
                    override fun onCreateActionMode(
                        mode: android.view.ActionMode?,
                        menu: Menu?,
                    ): Boolean {
                        menu?.add(0, MENU_COPY_COVER, 0, android.R.string.copy)
                        if (manga?.favorite == true && view.context.clipboardHasImage()) {
                            menu?.add(0, MENU_PASTE_COVER, 1, android.R.string.paste)
                        }
                        return true
                    }

                    override fun onPrepareActionMode(
                        mode: android.view.ActionMode?,
                        menu: Menu?,
                    ): Boolean = false

                    override fun onActionItemClicked(
                        mode: android.view.ActionMode?,
                        item: MenuItem?,
                    ): Boolean {
                        when (item?.itemId) {
                            MENU_COPY_COVER -> copyCoverToClipboard()
                            MENU_PASTE_COVER -> pasteCoverFromClipboard()
                            else -> return false
                        }
                        mode?.finish()
                        return true
                    }

                    override fun onDestroyActionMode(mode: android.view.ActionMode?) {
                        floatingActionMode = null
                    }
                },
                android.view.ActionMode.TYPE_FLOATING,
            )
    }

    private fun copyCoverToClipboard() {
        val context = view?.context ?: return
        val cover = presenter.shareCover() ?: return
        val uri = cover.getUriCompat(context)
        context.clipboardManager.setPrimaryClip(ClipData.newUri(context.contentResolver, "Cover", uri))
    }

    private fun pasteCoverFromClipboard() {
        val context = view?.context ?: return
        val uri = context.getClipboardImageUri() ?: return
        openEditMangaDialogWithCover(uri)
    }

    // 8SIX -->
    private var epubChapters: List<Chapter> = emptyList()

    /** Export as EPUB: pick downloaded chapters (all checked, in reading order), then the file to write. */
    private fun chooseEpubChapters() {
        val activity = activity ?: return
        val downloaded =
            presenter.chapters
                .filter { it.isDownloaded }
                .map { it.chapter }
                .sortedWith(ChapterSort(presenter.manga, Injekt.get<ChapterFilter>(), presenter.preferences).sortComparator(true))
        if (downloaded.isEmpty()) return
        val checked = BooleanArray(downloaded.size) { true }
        activity
            .coverAlertDialog(themeColors.accent)
            .setTitle(R.string.export_as_epub)
            .setMultiChoiceItems(downloaded.map { it.name }.toTypedArray(), checked) { _, which, isChecked -> checked[which] = isChecked }
            .setPositiveButton(R.string.export_epub_action) { _, _ ->
                epubChapters = downloaded.filterIndexed { index, _ -> checked[index] }
                if (epubChapters.isEmpty()) return@setPositiveButton
                val intent =
                    Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/epub+zip")
                        .putExtra(Intent.EXTRA_TITLE, DiskUtil.buildValidFilename(presenter.manga.title) + ".epub")
                startActivityForResult(intent, CODE_EXPORT_EPUB)
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun exportEpub(uri: android.net.Uri) {
        val activity = activity ?: return
        val chapters = epubChapters
        val manga = presenter.manga
        activity.toast(R.string.exporting_epub)
        viewScope.launchIO {
            val result = runCatching { NovelEpubExporter(activity.applicationContext).export(manga, chapters, uri) }
            withUIContext {
                result
                    .onSuccess { count ->
                        activity.toast(activity.resources.getQuantityString(R.plurals.exported_epub_chapters, count, count))
                    }.onFailure {
                        Timber.e(it, "EPUB export failed")
                        activity.toast(it.message ?: activity.getString(R.string.unknown_error))
                    }
            }
        }
    }
    // 8SIX <--

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        // 8SIX: EPUB export target
        if (requestCode == CODE_EXPORT_EPUB) {
            data?.data?.takeIf { resultCode == Activity.RESULT_OK }?.let(::exportEpub)
            return
        }
        if (requestCode == 101) {
            if (data == null || resultCode != Activity.RESULT_OK) return
            val activity = activity ?: return
            try {
                val picked = data.data ?: return
                // 8SIX: framed (nudged and zoomed into the cover's shape) before it's used
                val componentActivity = activity as? androidx.activity.ComponentActivity
                val apply = { uri: android.net.Uri ->
                    try {
                        if (editMangaDialog != null) {
                            editMangaDialog?.updateCover(uri)
                        } else {
                            presenter.editCoverWithStream(uri)
                        }
                    } catch (error: IOException) {
                        activity.toast(R.string.failed_to_update_cover)
                        Timber.e(error)
                    }
                }
                if (componentActivity != null) {
                    CoverCropDialog(componentActivity, picked) { uri -> apply(uri) }.show()
                } else {
                    apply(picked)
                }
            } catch (error: IOException) {
                activity.toast(R.string.failed_to_update_cover)
                Timber.e(error)
            }
        }
    }

    override fun zoomImageFromThumb(thumbView: View) {
        if (fullCoverActive) return
        val drawable = binding.mangaCoverFull.drawable ?: return
        fullCoverActive = true
        drawable.alpha = 255
        val fullCoverDialog = FullCoverDialog(this, drawable, thumbView)
        fullCoverDialog.setOnDismissListener {
            fullCoverActive = false
        }
        fullCoverDialog.setOnCancelListener {
            fullCoverActive = false
        }
        fullCoverDialog.show()
    }

    companion object {
        const val UPDATE_EXTRA = "update"
        const val SMART_SEARCH_CONFIG_EXTRA = "smartSearchConfig"

        const val FROM_CATALOGUE_EXTRA = "from_catalogue"
        const val MANGA_EXTRA = "manga"
        private const val CODE_EXPORT_EPUB = 8603

        // 8SIX -->

        // The page of a manga by id, or null when it isn't in the database (deleted since a shortcut or stat was made). */
        fun forId(mangaId: Long): MangaDetailsController? =
            Injekt
                .get<DatabaseHelper>()
                .getManga(mangaId)
                .executeAsBlocking()
                ?.let { MangaDetailsController(it) }
        // 8SIX <--

        private const val MENU_COPY_COVER = 1

        // 8SIX: chapter long-press sheet entries
        private const val ITEM_PREVIOUS_READ = 0
        private const val ITEM_PREVIOUS_UNREAD = 1
        private const val ITEM_RANGE_READ = 2
        private const val ITEM_RANGE_UNREAD = 3
        private const val ITEM_WEBVIEW = 4
        private const val ITEM_BOOKMARK_COLOR = 5
        private const val ITEM_HIDE = 6
        private const val ITEM_TOGGLE_READ = 7
        private const val ITEM_TOGGLE_BOOKMARK = 8
        private const val ITEM_DOWNLOAD = 9

        // 8SIX -->

        /** Short side in px; still more pixels than the ~112x112 area Palette samples. */
        private const val PALETTE_DECODE_SIZE = 256

        // 8SIX <--
        private const val MENU_PASTE_COVER = 2

        private enum class RangeMode {
            Download,
            RemoveDownload,
            Read,
            Unread,
        }
    }

    inner class FloatingMangaDetailsActionModeCallback(
        private val textView: TextView?,
        private val showCopy: Boolean = true,
        private val isTag: Boolean = false,
        private val closeMode: Boolean = true,
    ) : android.view.ActionMode.Callback {
        constructor(
            text: String,
            showCopy: Boolean = true,
            searchSource: Boolean = false,
            closeMode: Boolean = true,
        ) : this(null, showCopy, searchSource, closeMode) {
            customText = text
        }

        private var customText: String? = null
        var authorText: String? = null
        var artistText: String? = null
        var isGlobalSearch: Boolean? = null
        val text: String
            get() {
                return customText ?: if (textView?.isTextSelectable == true) {
                    textView.text
                        .subSequence(textView.selectionStart, textView.selectionEnd)
                        .toString()
                } else {
                    textView?.text?.toString() ?: ""
                }
            }

        override fun onCreateActionMode(
            mode: android.view.ActionMode?,
            menu: Menu?,
        ): Boolean {
            mode?.menuInflater?.inflate(
                if (isTag) R.menu.manga_details_tag else R.menu.manga_details_title,
                menu,
            )
            menu?.findItem(R.id.action_copy)?.isVisible = showCopy
            var sourceMenuItem = menu?.findItem(R.id.action_source_search)
            sourceMenuItem?.isVisible = isTag && presenter.source is CatalogueSource && presenter.source.id != MERGED_SOURCE_ID
            val context = view?.context ?: return false
            val localItem = menu?.findItem(R.id.action_local_search) ?: return true
            localItem.isVisible = previousController !is FilteredLibraryController
            val library = context.getString(R.string.library).lowercase(Locale.getDefault())
            localItem.title = context.getString(R.string.search_, library)
            sourceMenuItem?.title = context.getString(R.string.search_, presenter.source.name)
            menu.findItem(R.id.action_search_author)?.title =
                context.getString(
                    R.string.search_,
                    context.getString(R.string.author).lowercase(Locale.getDefault()),
                )
            menu.findItem(R.id.action_search_artist)?.title =
                context.getString(
                    R.string.search_,
                    context.getString(R.string.artist).lowercase(Locale.getDefault()),
                )
            if (isTag) {
                if (previousController is BrowseSourceController) {
                    menu.removeItem(R.id.action_source_search)
                    sourceMenuItem = menu.add(0, R.id.action_source_search, 1, sourceMenuItem?.title)
                    sourceMenuItem?.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
                }
                sourceMenuItem?.icon = presenter.source.icon()
            }
            return true
        }

        override fun onPrepareActionMode(
            mode: android.view.ActionMode?,
            menu: Menu?,
        ): Boolean = false

        override fun onActionItemClicked(
            mode: android.view.ActionMode?,
            item: MenuItem?,
        ): Boolean {
            when (item?.itemId) {
                R.id.action_copy -> copyContentToClipboard(text, null)
                R.id.action_source_search -> sourceSearch(text)
                R.id.action_global_search, R.id.action_local_search -> {
                    if (authorText != null) {
                        mode?.menu?.findItem(R.id.action_copy)?.isVisible = false
                        mode?.menu?.findItem(R.id.action_local_search)?.isVisible = false
                        mode?.menu?.findItem(R.id.action_source_search)?.isVisible = false
                        mode?.menu?.findItem(R.id.action_global_search)?.isVisible = false
                        mode?.menu?.findItem(R.id.action_search_author)?.isVisible = true
                        mode?.menu?.findItem(R.id.action_search_artist)?.isVisible = true
                        isGlobalSearch = item.itemId == R.id.action_global_search
                        mode?.invalidate()
                        return true
                    } else if (item.itemId == R.id.action_global_search) {
                        globalSearch(text)
                    } else {
                        localSearch(text, isTag)
                    }
                }
                R.id.action_search_artist, R.id.action_search_author -> {
                    val subText =
                        (if (item.itemId == R.id.action_search_author) authorText else artistText)
                            ?: return false
                    if (isGlobalSearch == true) {
                        globalSearch(subText)
                    } else {
                        localSearch(subText, isTag)
                    }
                }
                R.id.action_select_all_tags -> {
                    showFloatingActionModeForAllTags()
                    return true
                }
                else -> return false
            }
            if (closeMode) {
                mode?.finish()
            }
            return true
        }

        override fun onDestroyActionMode(mode: android.view.ActionMode?) {
            if (showCopy) {
                floatingActionMode = null
            }
            if (textView is Chip) {
                textView.isActivated = false
            }
        }
    }

    inner class FloatingMangaDetailsAllActionModeCallback(
        chipGroup: ChipGroup,
    ) : android.view.ActionMode.Callback {
        private val chips = chipGroup.children.mapNotNull { it as? Chip }

        override fun onCreateActionMode(
            mode: android.view.ActionMode?,
            menu: Menu?,
        ): Boolean {
            mode?.menuInflater?.inflate(R.menu.manga_details_tag, menu)
            menu?.findItem(R.id.action_copy)?.isVisible = true
            menu?.findItem(R.id.action_global_search)?.isVisible = false
            menu?.findItem(R.id.action_select_all_tags)?.isVisible = false
            val sourceMenuItem = menu?.findItem(R.id.action_source_search)
            sourceMenuItem?.isVisible = presenter.source is CatalogueSource && presenter.source.id != MERGED_SOURCE_ID
            val context = view?.context ?: return false
            sourceMenuItem?.title = context.getString(R.string.search_, presenter.source.name)
            val localItem = menu?.findItem(R.id.action_local_search) ?: return true
            localItem.isVisible = previousController !is FilteredLibraryController
            val library = context.getString(R.string.library).lowercase(Locale.getDefault())
            localItem.title = context.getString(R.string.search_, library)
            return true
        }

        override fun onPrepareActionMode(
            mode: android.view.ActionMode?,
            menu: Menu?,
        ): Boolean = false

        override fun onActionItemClicked(
            mode: android.view.ActionMode?,
            item: MenuItem?,
        ): Boolean {
            val tags by lazy { chips.map { it.text.toString() }.toList() }
            when (item?.itemId) {
                R.id.action_copy -> copyContentToClipboard(tags.joinToString(", "), null)
                R.id.action_local_search -> localSearch(tags)
                R.id.action_source_search -> sourceSearch(tags)
                else -> return false
            }
            mode?.finish()
            return true
        }

        override fun onDestroyActionMode(mode: android.view.ActionMode?) {
            floatingActionMode = null
            chips.forEach {
                it.isActivated = false
            }
        }
    }
}
