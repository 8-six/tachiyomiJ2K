package eu.kanade.tachiyomi.ui.manga

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.text.method.LinkMovementMethod
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toDrawable
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.inSpans
import androidx.core.text.scale
import androidx.core.view.children
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.TextViewCompat
import androidx.transition.TransitionSet
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat
import coil.request.CachePolicy
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonGroup
import com.google.android.material.carousel.CarouselLayoutManager
import com.google.android.material.chip.Chip
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.image.coil.LibraryMangaImageTarget
import eu.kanade.tachiyomi.data.image.coil.loadManga
import eu.kanade.tachiyomi.databinding.ChapterHeaderItemBinding
import eu.kanade.tachiyomi.databinding.MangaHeaderItemBinding
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.ui.base.holder.BaseFlexibleViewHolder
import eu.kanade.tachiyomi.ui.reader.viewer.missingChaptersCount
import eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchCardAdapter
import eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchMangaItem
import eu.kanade.tachiyomi.util.isLocal
import eu.kanade.tachiyomi.util.lang.toNormalized
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.hueShiftedTo
import eu.kanade.tachiyomi.util.system.isInNightMode
import eu.kanade.tachiyomi.util.view.Motion
import eu.kanade.tachiyomi.util.view.backgroundColor
import kotlin.FloatArray
import kotlin.math.abs

@SuppressLint("ClickableViewAccessibility")
class MangaHeaderHolder(
    view: View,
    private val adapter: MangaDetailsAdapter,
    startExpanded: Boolean,
    private val isTablet: Boolean = false,
) : BaseFlexibleViewHolder(view, adapter) {
    val binding: MangaHeaderItemBinding? =
        try {
            MangaHeaderItemBinding.bind(view)
        } catch (e: Exception) {
            null
        }
    private val chapterBinding: ChapterHeaderItemBinding? =
        try {
            ChapterHeaderItemBinding.bind(view)
        } catch (e: Exception) {
            null
        }

    // Captured once at inflation, before any tinting - the theme's own resolved text colors,
    // used as the base that applyTextColorTint() hue-shifts from on every recolor.
    private val baseTitleColor = binding?.title?.currentTextColor
    private val baseAuthorColor = binding?.mangaAuthor?.currentTextColor
    private val baseStatusColor = binding?.mangaStatus?.currentTextColor
    private val baseSourceColor = binding?.mangaSource?.currentTextColor
    private val baseSummaryLabelColor = binding?.mangaSummaryLabel?.currentTextColor
    private val baseSummaryColor = binding?.mangaSummary?.currentTextColor
    private val baseChaptersTitleColor = (binding?.chaptersTitle ?: chapterBinding?.chaptersTitle)?.currentTextColor
    private val baseFiltersTextColor = (binding?.filtersText ?: chapterBinding?.filtersText)?.currentTextColor
    private val baseWebviewIconColor = binding?.webviewButton?.iconTint?.defaultColor
    private val baseShareIconColor = binding?.shareButton?.iconTint?.defaultColor

    private var showReadingButton = true
    private var showMoreButton = true
    var hadSelection = false
    private var canCollapse = true
    private var forceFavoriteButtonResize = false

    init {

        if (binding == null) {
            with(chapterBinding) {
                this ?: return@with
                chapterLayout.setOnClickListener { adapter.delegate.showChapterFilter() }
            }
        }
        with(binding) {
            this ?: return@with
            startReadingButton.transitionName = "details start reading transition"
            chapterLayout.setOnClickListener { adapter.delegate.showChapterFilter() }
            startReadingButton.setOnClickListener { adapter.delegate.readNextChapter(it) }
            topView.updateLayoutParams<ConstraintLayout.LayoutParams> {
                height = adapter.delegate.topCoverHeight()
            }
            moreButton.setOnClickListener {
                expandDesc(true)
            }
            mangaSummary.setOnClickListener {
                if (moreButton.isVisible) {
                    expandDesc(true)
                } else if (!hadSelection) {
                    collapseDesc(true)
                } else {
                    hadSelection = false
                }
            }
            mangaSummary.setOnLongClickListener {
                if (mangaSummary.isTextSelectable &&
                    !adapter.recyclerView.canScrollVertically(
                        -1,
                    )
                ) {
                    (adapter.delegate as MangaDetailsController).binding.swipeRefresh.isEnabled =
                        false
                }
                false
            }
            mangaSummary.setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    view.requestFocus()
                }
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    hadSelection = mangaSummary.hasSelection()
                    (adapter.delegate as MangaDetailsController).binding.swipeRefresh.isEnabled =
                        true
                }
                false
            }
            lessButton.setOnClickListener {
                collapseDesc(true)
            }

            webviewButton.setOnClickListener { adapter.delegate.openInWebView() }
            shareButton.setOnClickListener { adapter.delegate.prepareToShareManga() }
            favoriteButton.setOnClickListener {
                adapter.delegate.favoriteManga(false)
            }
            favoriteButton.setOnLongClickListener {
                adapter.delegate.favoriteManga(true)
                true
            }
            title.setOnClickListener { view ->
                title.text?.toString()?.toNormalized()?.let {
                    adapter.delegate.showFloatingActionMode(view as TextView, it)
                }
            }
            title.setOnLongClickListener {
                title.text?.toString()?.toNormalized()?.let {
                    adapter.delegate.copyContentToClipboard(it, R.string.title)
                }
                true
            }
            mangaAuthor.setOnClickListener { view ->
                mangaAuthor.text?.toString()?.let {
                    adapter.delegate.showFloatingActionMode(view as TextView, it)
                }
            }
            mangaAuthor.setOnLongClickListener {
                mangaAuthor.text?.toString()?.let {
                    adapter.delegate.copyContentToClipboard(it, R.string.author)
                }
                true
            }
            mangaSummary.customSelectionActionModeCallback = adapter.delegate.customActionMode(mangaSummary)
            mangaSummary.movementMethod = LinkMovementMethod.getInstance()
            applyBlur()
            mangaCover.setOnClickListener { adapter.delegate.zoomImageFromThumb(coverCard) }
            mangaCover.setOnLongClickListener { view ->
                adapter.delegate.showCoverContextMenu(view)
                true
            }
            trackButton.setOnClickListener { adapter.delegate.showTrackingSheet() }
            if (startExpanded) {
                expandDesc()
            } else {
                collapseDesc()
            }
            if (isTablet) {
                chapterLayout.isVisible = false
                expandDesc()
            }
        }
    }

    private fun applyBlur() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding?.backdrop?.alpha = 0.2f
            binding?.backdrop?.setRenderEffect(
                RenderEffect.createBlurEffect(
                    20f,
                    20f,
                    Shader.TileMode.MIRROR,
                ),
            )
        }
    }

    private fun expandDesc(animated: Boolean = false) {
        binding ?: return
        if (binding.moreButton.isVisible || isTablet) {
            androidx.transition.TransitionManager.endTransitions(adapter.controller.binding.recycler)
            // 8SIX: the transition starts before anything changes, so it sees the chips appear and fades them in
            // instead of them popping in at their new place
            val animate = animated && Motion.enabled
            if (animate) beginDescTransition()
            binding.mangaSummary.maxLines = Integer.MAX_VALUE
            binding.mangaSummary.minHeight = 0
            binding.mangaSummary.setTextIsSelectable(true)
            setDescription()
            binding.mangaGenresTags.isVisible = true
            updateGenresRow()
            binding.lessButton.isVisible = !isTablet
            binding.moreButtonGroup.isVisible = false
            updateDescFade()
            if (animate) {
                val animVector = AnimatedVectorDrawableCompat.create(binding.root.context, R.drawable.anim_expand_more_to_less)
                binding.lessButton.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, animVector, null)
                animVector?.start()
            }
            binding.title.maxLines = Integer.MAX_VALUE
            binding.mangaAuthor.maxLines = Integer.MAX_VALUE
            binding.mangaSummary.requestFocus()
        }
    }

    // 8SIX -->

    /**
     * Animates the description growing or shrinking. The one-line genre row and the full list start at the same place,
     * so the first line stays put while the rest fades in or out; nothing slides.
     */
    private fun beginDescTransition() {
        val binding = binding ?: return
        val transition =
            TransitionSet()
                .addTransition(androidx.transition.ChangeBounds())
                .addTransition(androidx.transition.Fade())
        // The same easing and duration as the chevron's own morph (anim_expand_*), so they finish together
        transition.duration = Motion.MEDIUM2
        transition.interpolator = Motion.standard
        androidx.transition.TransitionManager.beginDelayedTransition(adapter.controller.binding.recycler, transition)
    }

    /**
     * The fade over the last line only shows while the description is folded and fills its lines; a one or two line
     * description is shown whole. Not part of [moreButtonGroup], whose visibility the layout reapplies on every pass.
     */
    private fun updateDescFade() {
        val binding = binding ?: return
        val filled = binding.mangaSummary.layout?.let { it.lineCount >= COLLAPSED_DESC_LINES } ?: true
        binding.moreBgGradient.isVisible = binding.moreButtonGroup.isVisible && filled
    }
    // 8SIX <--

    private fun collapseDesc(animated: Boolean = false) {
        binding ?: return
        if (isTablet || !canCollapse) return
        val animate = animated && Motion.enabled
        if (animated) {
            androidx.transition.TransitionManager.endTransitions(adapter.controller.binding.recycler)
        }
        if (animate) {
            val animVector =
                AnimatedVectorDrawableCompat.create(
                    binding.root.context,
                    R.drawable.anim_expand_less_to_more,
                )
            binding.moreButton.setCompoundDrawablesRelativeWithIntrinsicBounds(
                null,
                null,
                animVector,
                null,
            )
            animVector?.start()
            beginDescTransition()
        }
        binding.moreButtonGroup.isVisible = true
        binding.mangaSummary.setTextIsSelectable(false)
        binding.mangaSummary.isClickable = true
        binding.mangaSummary.maxLines = COLLAPSED_DESC_LINES
        // The chevron sits on the last line: a shorter text would let its 48dp touch target reach the buttons above
        binding.mangaSummary.minHeight = 48.dpToPx
        setDescription()
        updateDescFade()
        binding.mangaGenresTags.isVisible = false
        updateGenresRow()
        binding.lessButton.isVisible = false
        binding.title.maxLines = 4
        binding.mangaAuthor.maxLines = 2
        adapter.recyclerView.post {
            adapter.delegate.updateScroll()
        }
    }

    // 8SIX: one Markwon for the app and the rendered text cached per description, see [DescriptionRenderer]
    private fun renderImages() = adapter.preferences.renderDescriptionImages().get()

    private fun setDescription() {
        if (binding != null) {
            val desc =
                adapter.controller
                    .mangaPresenter()
                    .manga.description
            binding.mangaSummary.text =
                when {
                    desc.isNullOrBlank() -> itemView.context.getString(R.string.no_description)
                    // 8SIX: rendered like the expanded text, only on fewer lines
                    binding.mangaSummary.maxLines != Int.MAX_VALUE ->
                        DescriptionRenderer.render(itemView.context, desc, collapsed = true, renderImages())
                    else -> DescriptionRenderer.render(itemView.context, desc, collapsed = false, renderImages())
                }
            // setTextIsSelectable() resets the movement method, so it must be re-applied
            // after every text/selectable change or link taps fall through to the row click.
            binding.mangaSummary.movementMethod = LinkMovementMethod.getInstance()
        }
    }

    fun bindChapters() {
        val presenter = adapter.delegate.mangaPresenter()
        val count = presenter.chapters.size
        val titleText = chaptersTitleText(count, presenter)
        if (binding != null) {
            binding.chaptersTitle.text = titleText
            binding.filtersText.text = presenter.currentFilters()
        } else if (chapterBinding != null) {
            chapterBinding.chaptersTitle.text = titleText
            chapterBinding.filtersText.text = presenter.currentFilters()
        }
    }

    private fun chaptersTitleText(
        count: Int,
        presenter: MangaDetailsPresenter,
    ): CharSequence {
        val base = itemView.resources.getQuantityString(R.plurals.chapters_plural, count, count)
        val missingCount = missingChapterCount(presenter)
        val showMissing = missingCount > 0 && adapter.preferences.showChapterMissingWarnings().get()
        if (!showMissing) return base
        return buildSpannedString {
            append(base)
            append(" ")
            inSpans(StyleSpan(Typeface.NORMAL)) {
                scale(0.75f) {
                    color(itemView.context.getResourceColor(R.attr.colorError)) {
                        append(
                            "(" +
                                itemView.context.getString(
                                    R.string.missing_chapters_count,
                                    missingCount,
                                ) + ")",
                        )
                    }
                }
            }
        }
    }

    private fun missingChapterCount(presenter: MangaDetailsPresenter): Int = missingChaptersCount(presenter.chapters.map { it.chapter })

    @SuppressLint("SetTextI18n")
    fun bind(
        item: MangaHeaderItem,
        manga: Manga,
    ) {
        val presenter = adapter.delegate.mangaPresenter()
        if (binding == null) {
            if (chapterBinding != null) {
                val count = presenter.chapters.size
                chapterBinding.chaptersTitle.text = chaptersTitleText(count, presenter)
                chapterBinding.filtersText.text = presenter.currentFilters()
                applyTextColorTint()
                adapter.delegate.themeColors().accent?.let {
                    chapterBinding.filterButton.imageTintList = ColorStateList.valueOf(it)
                }
            }
            return
        }
        binding.title.text = manga.title

        setGenreTags(binding, manga)

        if (manga.hasSameAuthorAndArtist) {
            binding.mangaAuthor.text = manga.author?.trim()
        } else {
            binding.mangaAuthor.text = listOfNotNull(manga.author?.trim(), manga.artist?.trim()).joinToString(", ")
        }
        setDescription()
        // KMK -->
        bindSuggestions()
        // KMK <--

        binding.mangaSummary.post {
            if (binding.subItemGroup.isVisible) {
                if (binding.mangaSummary.lineCount < 3 &&
                    manga.genre.isNullOrBlank() &&
                    binding.moreButton.isVisible &&
                    manga.initialized
                ) {
                    expandDesc()
                    binding.lessButton.isVisible = false
                    showMoreButton = binding.lessButton.isVisible
                    canCollapse = false
                }
            }
            if (adapter.hasFilter()) {
                collapse()
            } else {
                expand()
            }
            // 8SIX: the text is measured now, so the fade knows whether it fills the folded lines
            updateDescFade()
        }
        // 8SIX: not "About this manga": the series-type noun came out plural in some languages ("mangás")
        binding.mangaSummaryLabel.setText(R.string.description)
        with(binding.favoriteButton) {
            icon =
                ContextCompat.getDrawable(
                    itemView.context,
                    when {
                        item.isLocked -> R.drawable.ic_lock_24dp
                        manga.favorite -> R.drawable.ic_heart_24dp
                        else -> R.drawable.ic_heart_outline_24dp
                    },
                )
            text =
                itemView.resources.getString(
                    when {
                        item.isLocked -> R.string.unlock
                        manga.favorite -> R.string.in_library
                        else -> R.string.add_to_library
                    },
                )
            isChecked = !item.isLocked && manga.favorite
            adapter.delegate.setFavButtonPopup(this)
            // MaterialButtonGroup locks the button's width on first pass, so resetting the width
            // forces a readjustment
            if (forceFavoriteButtonResize) {
                forceFavoriteButtonResize = false
                updateLayoutParams<ViewGroup.LayoutParams> { width = ViewGroup.LayoutParams.WRAP_CONTENT }
            }
        }
        binding.trueBackdrop.setBackgroundColor(
            adapter.delegate.themeColors().cover
                ?: itemView.context.getResourceColor(R.attr.background),
        )
        applyBackgroundTint(binding)
        applyTextColorTint()

        val tracked = presenter.isTracked() && !item.isLocked

        with(binding.trackButton) {
            isVisible = presenter.hasTrackers()
            text =
                itemView.context.getString(
                    if (tracked) {
                        R.string.tracked
                    } else {
                        R.string.tracking
                    },
                )

            icon =
                ContextCompat.getDrawable(
                    itemView.context,
                    if (tracked) R.drawable.ic_check_24dp else R.drawable.ic_sync_24dp,
                )
            isChecked = tracked
        }

        with(binding.startReadingButton) {
            val nextChapter = presenter.getNextUnreadChapter()
            showReadingButton = presenter.chapters.isNotEmpty() && !item.isLocked && !adapter.hasFilter()
            // 8SIX: the floating button takes its place, except on tablets where the header has room for it
            isVisible = showReadingButton && isTablet
            isEnabled = (nextChapter != null)
            text =
                if (nextChapter != null) {
                    val number = adapter.decimalFormat.format(nextChapter.chapter_number.toDouble())
                    if (nextChapter.chapter_number > 0) {
                        resources.getString(
                            if (nextChapter.last_page_read > 0) {
                                R.string.continue_reading_chapter_
                            } else {
                                R.string.start_reading_chapter_
                            },
                            number,
                        )
                    } else {
                        resources.getString(
                            if (nextChapter.last_page_read > 0) {
                                R.string.continue_reading
                            } else {
                                R.string.start_reading
                            },
                        )
                    }
                } else {
                    resources.getString(R.string.all_chapters_read)
                }
            // 8SIX: nothing to start once everything is read, so it's hidden then. The floating button only names the
            // chapter, its icon tells starting (play) from resuming (history)
            val resume = (nextChapter?.last_page_read ?: 0) > 0
            val fabText =
                if (nextChapter != null && nextChapter.chapter_number > 0) {
                    resources.getString(R.string.chapter_, adapter.decimalFormat.format(nextChapter.chapter_number.toDouble()))
                } else {
                    text.toString()
                }
            adapter.delegate.updateReadingFab(fabText, resume, showReadingButton && nextChapter != null)
        }

        val count = presenter.chapters.size
        binding.chaptersTitle.text = chaptersTitleText(count, presenter)

        binding.topView.updateLayoutParams<ConstraintLayout.LayoutParams> {
            height = adapter.delegate.topCoverHeight()
        }

        binding.mangaStatus.isVisible = manga.status != 0
        binding.mangaStatus.text = (
            itemView.context.getString(
                when (manga.status) {
                    SManga.ONGOING -> R.string.ongoing
                    SManga.COMPLETED -> R.string.completed
                    SManga.LICENSED -> R.string.licensed
                    SManga.PUBLISHING_FINISHED -> R.string.publishing_finished
                    SManga.CANCELLED -> R.string.cancelled
                    SManga.ON_HIATUS -> R.string.on_hiatus
                    else -> R.string.unknown_status
                },
            )
        )
        with(binding.mangaSource) {
            val enabledLanguages = presenter.preferences.enabledLanguages().get()

            text =
                buildSpannedString {
                    append(presenter.source.nameBasedOnEnabledLanguages(enabledLanguages))
                    if (presenter.source is SourceManager.StubSource &&
                        presenter.source.name != presenter.source.id.toString()
                    ) {
                        scale(0.9f) {
                            append(" (${context.getString(R.string.source_not_installed)})")
                        }
                    }
                }
        }

        binding.filtersText.text = presenter.currentFilters()

        if (manga.isLocal()) {
            (binding.buttonLayout as ViewGroup).removeView(binding.webviewButton)
            binding.buttonLayout.removeView(binding.shareButton)
        }

        if (!manga.initialized) return
        updateCover(manga)
        if (adapter.preferences.themeMangaDetails()) {
            updateColors(false)
        }
    }

    /** What the genre chips on screen were built from; null until the first build */
    private var genreChipsKey: List<Any?>? = null
    private var genreColorsKey: List<Int>? = null

    private fun setGenreTags(
        binding: MangaHeaderItemBinding,
        manga: Manga,
    ) {
        with(binding.mangaGenresTags) {
            val dark = context.isInNightMode()
            val amoled =
                adapter.delegate
                    .mangaPresenter()
                    .preferences
                    .themeDarkAmoled()
                    .get()
            val baseTagColor = context.getResourceColor(R.attr.background)
            val tagAccentColor = adapter.delegate.themeColors().accent
            val bgArray = FloatArray(3)
            val accentArray = FloatArray(3)

            ColorUtils.colorToHSL(baseTagColor, bgArray)
            ColorUtils.colorToHSL(tagAccentColor ?: context.getResourceColor(R.attr.colorPrimary), accentArray)
            val downloadedColor =
                ColorUtils.setAlphaComponent(
                    ColorUtils.HSLToColor(
                        floatArrayOf(
                            if (tagAccentColor != null) accentArray[0] else bgArray[0],
                            bgArray[1],
                            (
                                when {
                                    amoled && dark -> 0.1f
                                    dark -> 0.225f
                                    else -> if (abs(bgArray[2] - 0.85f) > 0.1f) 0.85f else 0.75f
                                }
                            ),
                        ),
                    ),
                    199,
                )
            val textColor =
                ColorUtils.HSLToColor(
                    floatArrayOf(
                        accentArray[0],
                        accentArray[1],
                        if (dark) 0.945f else 0.175f,
                    ),
                )
            val states =
                arrayOf(
                    intArrayOf(-android.R.attr.state_activated),
                    intArrayOf(),
                )
            val colors =
                intArrayOf(
                    downloadedColor,
                    ColorUtils.blendARGB(
                        downloadedColor,
                        context.getResourceColor(R.attr.colorControlNormal),
                        0.25f,
                    ),
                )
            // 8SIX: bind runs on every refresh; inflating the chips again (twice, for the one-line row) is
            // the slowest part of opening a series, so rebuild them only when the genres or colors change
            val chipsKey = listOf(manga.genre, binding.mangaGenresRow != null)
            val colorsKey = listOf(downloadedColor, textColor, colors[1])
            if (chipsKey == genreChipsKey && colorsKey == genreColorsKey) {
                updateGenresRow()
                return@with
            }
            val colorStateList = ColorStateList(states, colors)
            genreColorsKey = colorsKey
            // The cover's colors arrive after the first bind: recolor the chips there are instead of
            // inflating them all again
            if (chipsKey == genreChipsKey) {
                listOfNotNull(this, binding.mangaGenresRow).forEach { group ->
                    group.children.forEach { chip ->
                        (chip as? Chip)?.chipBackgroundColor = colorStateList
                        (chip as? Chip)?.setTextColor(textColor)
                    }
                }
                updateGenresRow()
                return@with
            }
            genreChipsKey = chipsKey
            removeAllViews()
            // 8SIX: the same chips go in the one-line row shown while the description is collapsed
            binding.mangaGenresRow?.removeAllViews()
            if (manga.genre.isNullOrBlank().not()) {
                (manga.getGenres() ?: emptyList()).forEach { genreText ->
                    listOfNotNull(this, binding.mangaGenresRow).forEach { group ->
                        val chip =
                            LayoutInflater.from(binding.root.context).inflate(
                                R.layout.genre_chip,
                                group,
                                false,
                            ) as Chip
                        val id = View.generateViewId()
                        chip.id = id
                        chip.chipBackgroundColor = colorStateList
                        chip.setTextColor(textColor)
                        chip.text = genreText
                        chip.setOnClickListener {
                            adapter.delegate.onTagClicked(genreText)
                        }
                        chip.setOnLongClickListener {
                            adapter.delegate.onTagLongClicked(genreText)
                            true
                        }
                        group.addView(chip)
                    }
                }
            }
            updateGenresRow()
        }
    }

    // 8SIX -->

    /**
     * The one-line genre row shows while the full chip list doesn't: the description is collapsed, the header isn't
     * (selecting chapters) and it's not a tablet, where the list always shows.
     */
    private fun updateGenresRow() {
        val binding = binding ?: return
        val row = binding.mangaGenresRowScroll ?: return
        row.isVisible =
            !isTablet &&
            binding.mangaSummary.isVisible &&
            !binding.mangaGenresTags.isVisible &&
            (binding.mangaGenresRow?.childCount ?: 0) > 0
    }
    // 8SIX <--

    /** Marks that the next bind() should force the favorite button to re-measure its width */
    fun requestFavoriteButtonResize() {
        forceFavoriteButtonResize = true
    }

    fun clearDescFocus() {
        binding ?: return
        binding.mangaSummary.setTextIsSelectable(false)
        binding.mangaSummary.movementMethod = LinkMovementMethod.getInstance()
        binding.mangaSummary.clearFocus()
    }

    fun setTopHeight(newHeight: Int) {
        binding ?: return
        if (newHeight == binding.topView.height) return
        binding.topView.updateLayoutParams<ConstraintLayout.LayoutParams> {
            height = newHeight
        }
    }

    fun setBackDrop(color: Int) {
        binding ?: return
        binding.trueBackdrop.setBackgroundColor(color)
    }

    /** Shifts the header/chapter-list text colors' hue to match the accent color, keeping their own saturation/lightness */
    private fun applyTextColorTint() {
        val accent = adapter.delegate.themeColors().accent
        binding?.let {
            baseTitleColor?.let { c -> it.title.setTextColor(c.hueShiftedTo(accent)) }
            baseAuthorColor?.let { c -> it.mangaAuthor.setTextColor(c.hueShiftedTo(accent)) }
            baseStatusColor?.let { c -> it.mangaStatus.setTextColor(c.hueShiftedTo(accent)) }
            baseSourceColor?.let { c -> it.mangaSource.setTextColor(c.hueShiftedTo(accent)) }
            baseSummaryLabelColor?.let { c -> it.mangaSummaryLabel.setTextColor(c.hueShiftedTo(accent)) }
            baseSummaryColor?.let { c -> it.mangaSummary.setTextColor(c.hueShiftedTo(accent)) }
            baseChaptersTitleColor?.let { c -> it.chaptersTitle.setTextColor(c.hueShiftedTo(accent)) }
            baseFiltersTextColor?.let { c -> it.filtersText.setTextColor(c.hueShiftedTo(accent)) }
        }
        chapterBinding?.let {
            baseChaptersTitleColor?.let { c -> it.chaptersTitle.setTextColor(c.hueShiftedTo(accent)) }
            baseFiltersTextColor?.let { c -> it.filtersText.setTextColor(c.hueShiftedTo(accent)) }
        }
    }

    /** Tints the plain-background fill areas around the backdrop and "more" fade with the page's themed background */
    private fun applyBackgroundTint(binding: MangaHeaderItemBinding) {
        val bgColor =
            adapter.delegate.themeColors().background
                ?: itemView.context.getResourceColor(R.attr.background)
        binding.backdropGradient.backgroundTintList = ColorStateList.valueOf(bgColor)
        binding.backdropFill.setBackgroundColor(bgColor)
        binding.moreBgGradient.backgroundTintList = ColorStateList.valueOf(bgColor)
        binding.trueBackdrop.setBackgroundColor(bgColor)
    }

    fun updateColors(updateAll: Boolean = true) {
        val accentColor = adapter.delegate.themeColors().accent ?: return
        if (binding == null) {
            if (chapterBinding != null) {
                chapterBinding.filterButton.imageTintList = ColorStateList.valueOf(accentColor)
                applyTextColorTint()
            }
            return
        }
        val manga = adapter.presenter.manga
        with(binding) {
            applyTextColorTint()
            applyBackgroundTint(binding)
            TextViewCompat.setCompoundDrawableTintList(
                moreButton,
                ColorStateList.valueOf(accentColor),
            )
            moreButton.setTextColor(accentColor)
            TextViewCompat.setCompoundDrawableTintList(
                lessButton,
                ColorStateList.valueOf(accentColor),
            )
            lessButton.setTextColor(accentColor)

            filterButton.imageTintList = ColorStateList.valueOf(accentColor)

            val states =
                arrayOf(
                    intArrayOf(-android.R.attr.state_enabled),
                    intArrayOf(),
                )

            val colors =
                intArrayOf(
                    ColorUtils.setAlphaComponent(
                        root.context.getResourceColor(R.attr.tabBarIconInactive),
                        43,
                    ),
                    accentColor,
                )

            startReadingButton.backgroundTintList = ColorStateList(states, colors)

            val textColors =
                intArrayOf(
                    ColorUtils.setAlphaComponent(
                        root.context.getResourceColor(R.attr.colorOnSurface),
                        97,
                    ),
                    contrastingTextColor(accentColor),
                )
            val overflowButton =
                buttonLayout
                    .children
                    .first { it.tag == MaterialButtonGroup.OVERFLOW_BUTTON_TAG } as? MaterialButton
            overflowButton ?.iconTint = ColorStateList.valueOf(accentColor)
            startReadingButton.setTextColor(ColorStateList(states, textColors))
            adapter.delegate.tintReadingFab(ColorStateList(states, colors), ColorStateList(states, textColors))
            baseWebviewIconColor?.let { webviewButton.iconTint = ColorStateList.valueOf(it.hueShiftedTo(accentColor)) }
            baseShareIconColor?.let { shareButton.iconTint = ColorStateList.valueOf(it.hueShiftedTo(accentColor)) }

            val checkedStates =
                arrayOf(
                    intArrayOf(android.R.attr.state_checked),
                    intArrayOf(),
                )
            val buttonOutlineColor =
                contrastSafeOutlineColor(
                    root.context.getResourceColor(R.attr.colorOutlineVariant).hueShiftedTo(accentColor),
                    binding.backdropFill.backgroundColor ?: root.context.getResourceColor(R.attr.background),
                )
            // Checked favorite/track buttons already get a filled background, so the outline
            // would be redundant there - only the icon-only buttons keep it in every state.
            val checkableOutline = ColorStateList(checkedStates, intArrayOf(Color.TRANSPARENT, buttonOutlineColor))
            val outlineColorList = ColorStateList.valueOf(buttonOutlineColor)
            favoriteButton.strokeColor = checkableOutline
            trackButton.strokeColor = checkableOutline
            webviewButton.strokeColor = outlineColorList
            shareButton.strokeColor = outlineColorList

            val onBGHsl = FloatArray(3)
            val accentHsl = FloatArray(3)
            ColorUtils.colorToHSL(root.context.getResourceColor(R.attr.colorOnBackground), onBGHsl)
            ColorUtils.colorToHSL(accentColor, accentHsl)

            var checkedIconColor =
                ColorUtils.HSLToColor(
                    floatArrayOf(
                        accentHsl[0],
                        onBGHsl[1],
                        onBGHsl[2],
                    ),
                )
            val bgCheckedColor =
                ColorUtils.setAlphaComponent(
                    ColorUtils.blendARGB(
                        accentColor,
                        binding.backdropFill.backgroundColor ?: root.context.getResourceColor(R.attr.background),
                        0.706f,
                    ),
                    255,
                )
            val bgCheckedColors =
                intArrayOf(
                    bgCheckedColor,
                    Color.TRANSPARENT,
                )
            val checkedTextColors =
                intArrayOf(
                    contrastingTextColor(bgCheckedColor),
                    root.context.getResourceColor(R.attr.colorOnBackground).hueShiftedTo(accentColor),
                )
            // Some themes have colorful text/icons by default with not good contrast
            if (ColorUtils.calculateContrast(checkedIconColor, bgCheckedColor) < 5) {
                val dark = root.context.isInNightMode()
                checkedIconColor =
                    ColorUtils.HSLToColor(
                        floatArrayOf(
                            accentHsl[0],
                            onBGHsl[1],
                            onBGHsl[2] + (0.25f * if (dark) 1 else -1),
                        ),
                    )
            }
            val checkedColors =
                intArrayOf(
                    checkedIconColor,
                    root.context.getResourceColor(R.attr.colorOnSurfaceVariant).hueShiftedTo(accentColor),
                )
            trackButton.setTextColor(ColorStateList(checkedStates, checkedTextColors))
            favoriteButton.setTextColor(ColorStateList(checkedStates, checkedTextColors))
            trackButton.iconTint = ColorStateList(checkedStates, checkedColors)
            favoriteButton.iconTint = ColorStateList(checkedStates, checkedColors)
            trackButton.backgroundTintList = ColorStateList(checkedStates, bgCheckedColors)
            favoriteButton.backgroundTintList = ColorStateList(checkedStates, bgCheckedColors)
            if (updateAll) {
                setGenreTags(this, manga)
            }
        }
    }

    /** Picks whichever of black/white has higher contrast against [background], guaranteeing WCAG AA-level legibility regardless of the cover's extracted accent hue. */
    private fun contrastingTextColor(background: Int): Int {
        val fullBackground = ColorUtils.setAlphaComponent(background, 255)
        val whiteContrast = ColorUtils.calculateContrast(Color.WHITE, fullBackground)
        val blackContrast = ColorUtils.calculateContrast(Color.BLACK, fullBackground)
        return if (whiteContrast >= blackContrast) Color.WHITE else Color.BLACK
    }

    /**
     * A themed [outline] hue-shifted to the accent, nudged away from [background]'s own lightness
     * if that leaves too little contrast to read as a border (e.g. a highly saturated background).
     */
    private fun contrastSafeOutlineColor(
        outline: Int,
        background: Int,
    ): Int {
        if (ColorUtils.calculateContrast(outline, ColorUtils.setAlphaComponent(background, 255)) >= 1.2f) return outline
        val bgHsl = FloatArray(3)
        ColorUtils.colorToHSL(background, bgHsl)
        val outlineHsl = FloatArray(3)
        ColorUtils.colorToHSL(outline, outlineHsl)
        outlineHsl[2] = (outlineHsl[2] + (0.25f * if (bgHsl[2] > 0.5f) -1 else 1)).coerceIn(0f, 1f)
        return ColorUtils.HSLToColor(outlineHsl)
    }

    // KMK -->

    // 8SIX -->
    private var suggestionsAdapter: GlobalSearchCardAdapter? = null
    private var lastBoundSuggestions: List<Manga>? = null
    // 8SIX <--

    /**
     * Shows manga of the same source found by title keywords under the description, in the same
     * carousel row as a global search result (8SIX: was a Compose row of plain covers).
     */
    fun bindSuggestions() {
        // 8SIX -->
        bindRelations()
        // 8SIX <--
        val binding = binding ?: return
        val controller = adapter.delegate
        val presenter = controller.mangaPresenter()
        val suggestions = presenter.suggestions
        val row = binding.suggestionsRow ?: return
        row.root.isVisible = suggestions.isNotEmpty()
        if (suggestions.isEmpty()) return
        // 8SIX -->
        val cards =
            suggestionsAdapter ?: setUpCardRow(row, R.string.suggestions) { controller.showSuggestions() }.also {
                suggestionsAdapter = it
            }
        // Every time, as the heading above takes the cover's colors once they're known
        row.title.setTextColor(binding.mangaSummaryLabel.currentTextColor)
        if (suggestions !== lastBoundSuggestions) {
            lastBoundSuggestions = suggestions
            cards.updateDataSet(suggestions.map { GlobalSearchMangaItem(it) })
        }
        // 8SIX <--
    }

    // 8SIX -->
    private var relationsAdapter: GlobalSearchCardAdapter? = null
    private var lastBoundRelations: List<Manga>? = null

    /** The sequels, prequels and other related series, each card labelled with how it relates. */
    private fun bindRelations() {
        val binding = binding ?: return
        val presenter = adapter.delegate.mangaPresenter()
        val relations = presenter.relations
        val row = binding.relationsRow ?: return
        row.root.isVisible = relations.isNotEmpty()
        if (relations.isEmpty()) return
        val cards = relationsAdapter ?: setUpCardRow(row, R.string.related_manga, null).also { relationsAdapter = it }
        row.title.setTextColor(binding.mangaSummaryLabel.currentTextColor)
        if (relations !== lastBoundRelations) {
            lastBoundRelations = relations
            val labels = presenter.relationLabels
            cards.updateDataSet(relations.map { GlobalSearchMangaItem(it, label = relationName(labels[it.id])) })
        }
    }

    private fun relationName(relation: String?): String? {
        val context = itemView.context
        return when (relation) {
            null -> null
            "prequel" -> context.getString(R.string.relation_prequel)
            "sequel" -> context.getString(R.string.relation_sequel)
            "parent", "series" -> context.getString(R.string.relation_parent)
            "side_story" -> context.getString(R.string.relation_side_story)
            "spin_off" -> context.getString(R.string.relation_spin_off)
            "alternative" -> context.getString(R.string.relation_alternative)
            "adaptation" -> context.getString(R.string.relation_adaptation)
            else -> context.getString(R.string.relation_other)
        }
    }

    /**
     * Makes a global search result row a manga page row: a carousel of cards under a heading like "About this"
     * (title small at its size and color), with room around it so the title isn't clipped and the cards don't crowd it.
     *
     * @param onTitleClick opens the full list; no arrow by the heading when null.
     */
    private fun setUpCardRow(
        row: eu.kanade.tachiyomi.databinding.SourceGlobalSearchControllerCardBinding,
        titleRes: Int,
        onTitleClick: (() -> Unit)?,
    ): GlobalSearchCardAdapter {
        val binding = binding!!
        val cards = GlobalSearchCardAdapter(adapter.delegate)
        row.recycler.layoutManager = CarouselLayoutManager()
        // A known height (the 180dp card plus its 4dp top margin) instead of wrap_content: measuring the
        // header then doesn't lay the carousel out, and new cards don't re-measure the whole header
        row.recycler.updateLayoutParams { height = 184.dpToPx }
        row.recycler.setHasFixedSize(true)
        row.recycler.adapter = cards
        row.progress.isVisible = false
        row.titleMoreIcon.isVisible = onTitleClick != null
        if (onTitleClick != null) row.titleWrapper.setOnClickListener { onTitleClick() }
        val appearance = android.util.TypedValue()
        itemView.context.theme.resolveAttribute(R.attr.textAppearanceTitleSmall, appearance, true)
        row.title.setTextAppearance(appearance.resourceId)
        row.title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, binding.mangaSummaryLabel.textSize)
        row.title.updatePadding(top = 8.dpToPx, bottom = 8.dpToPx)
        row.titleMoreIcon.updatePadding(top = 4.dpToPx, bottom = 4.dpToPx)
        row.root.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = 12.dpToPx }
        row.sourceCard.minimumHeight = 0
        row.sourceCard.updatePadding(top = 4.dpToPx, bottom = 8.dpToPx)
        row.sourceCard.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = 2.dpToPx }
        row.title.text = itemView.context.getString(titleRes)
        // Just the heading, on one line: the source is the manga's own, already shown above
        row.subtitle.isVisible = false
        return cards
    }
    // 8SIX <--
    // KMK <--

    fun updateTracking() {
        binding ?: return
        val presenter = adapter.delegate.mangaPresenter()
        val tracked = presenter.isTracked()
        with(binding.trackButton) {
            text =
                itemView.context.getString(
                    if (tracked) {
                        R.string.tracked
                    } else {
                        R.string.tracking
                    },
                )

            icon =
                ContextCompat.getDrawable(
                    itemView.context,
                    if (tracked) {
                        R.drawable
                            .ic_check_24dp
                    } else {
                        R.drawable.ic_sync_24dp
                    },
                )
            isChecked = tracked
        }
    }

    fun collapse() {
        binding ?: return
        if (!canCollapse) return
        binding.subItemGroup.isVisible = false
        adapter.delegate.holdReadingFab(true)
        updateGenresRow()
        binding.startReadingButton.isVisible = false
        if (binding.moreButton.isVisible || binding.moreButton.isInvisible) {
            binding.moreButtonGroup.isInvisible = !isTablet
        } else {
            binding.lessButton.isVisible = false
            binding.mangaGenresTags.isVisible = isTablet
            updateGenresRow()
        }
        updateDescFade()
    }

    fun updateCover(manga: Manga) {
        binding ?: return
        if (!manga.initialized) return
        val drawable = adapter.controller.binding.mangaCoverFull.drawable
        // mangaCover and backdrop show the same cover, decoded once and applied to both together
        // instead of two separate requests finishing at two separate, unsynced moments.
        binding.mangaCover.loadManga(
            manga,
            builder = {
                placeholder(drawable)
                error(drawable)
                // The placeholder is this same cover already, so refreshing shouldn't fade into
                // itself just because the memory cache entry it reads was invalidated
                crossfade(false)
                if (manga.favorite) networkCachePolicy(CachePolicy.READ_ONLY)
                diskCachePolicy(CachePolicy.READ_ONLY)
                // A plain lambda target doesn't start Animatable results or observe the lifecycle
                // to pause/resume them, so an animated cover needs the real target class for that.
                target(
                    object : LibraryMangaImageTarget(binding.mangaCover, manga) {
                        override fun onStart(placeholder: Drawable?) {
                            super.onStart(placeholder)
                            placeholder?.let { setBackdrop(it) }
                        }

                        override fun onSuccess(result: Drawable) {
                            super.onSuccess(result)
                            setBackdrop(result)
                        }
                    },
                )
            },
        )
    }

    private fun setBackdrop(drawable: Drawable) {
        val bitmap = (drawable as? BitmapDrawable)?.bitmap
        if (bitmap == null) {
            binding?.backdrop?.setImageDrawable(drawable)
            return
        }
        val yOffset = (bitmap.height / 2 * 0.33).toInt()
        binding?.backdrop?.setImageDrawable(
            Bitmap
                .createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height - yOffset)
                .toDrawable(itemView.resources),
        )
        applyBlur()
    }

    fun expand() {
        binding ?: return
        binding.subItemGroup.isVisible = true
        if (!showMoreButton) {
            binding.moreButtonGroup.isVisible = false
        } else {
            if (binding.mangaSummary.maxLines != Integer.MAX_VALUE) {
                binding.moreButtonGroup.isVisible = !isTablet
            } else {
                binding.lessButton.isVisible = !isTablet
                binding.mangaGenresTags.isVisible = true
                updateGenresRow()
            }
        }
        adapter.delegate.holdReadingFab(false)
        updateGenresRow()
        updateDescFade()
        binding.startReadingButton.isVisible = showReadingButton && isTablet
    }

    override fun onLongClick(view: View?): Boolean {
        super.onLongClick(view)
        return false
    }

    // 8SIX -->
    private companion object {
        /** Lines of the description shown while it is folded */
        const val COLLAPSED_DESC_LINES = 3
    }
    // 8SIX <--
}
