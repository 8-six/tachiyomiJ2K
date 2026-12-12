package eu.kanade.tachiyomi.ui.manga.chapter

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetBehavior
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.databinding.ChapterSortBottomSheetBinding
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.LocalSource
import eu.kanade.tachiyomi.source.online.all.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.manga.MangaDetailsController
import eu.kanade.tachiyomi.util.chapter.ChapterFilter
import eu.kanade.tachiyomi.util.chapter.ChapterUtil
import eu.kanade.tachiyomi.util.system.coverAlertDialog
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.setNegativeStateItems
import eu.kanade.tachiyomi.util.view.checkHeightThen
import eu.kanade.tachiyomi.util.view.setBottomEdge
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog
import eu.kanade.tachiyomi.widget.SortTextView
import kotlin.math.max

class ChaptersSortBottomSheet(
    private val controller: MangaDetailsController,
) : E2EBottomSheetDialog<ChapterSortBottomSheetBinding>(controller.activity!!, controller.themeColors().accent) {
    val activity = controller.activity!!

    private val presenter = controller.presenter

    override fun createBinding(inflater: LayoutInflater) = ChapterSortBottomSheetBinding.inflate(inflater)

    init {
        val height = (activity as? MainActivity)?.cachedSystemInsets?.bottom ?: 0
        sheetBehavior.peekHeight = 470.dpToPx + height

        sheetBehavior.addBottomSheetCallback(
            object : BottomSheetBehavior.BottomSheetCallback() {
                override fun onSlide(
                    bottomSheet: View,
                    progress: Float,
                ) {
                    if (progress.isNaN()) {
                        binding.pill.alpha = 0f
                    } else {
                        binding.pill.alpha = (1 - max(0f, progress)) * 0.25f
                    }
                }

                override fun onStateChanged(
                    p0: View,
                    state: Int,
                ) {
                    if (state == BottomSheetBehavior.STATE_EXPANDED) {
                        sheetBehavior.skipCollapsed = true
                    }
                }
            },
        )
    }

    override fun onStart() {
        super.onStart()
        sheetBehavior.skipCollapsed = true
    }

    /**
     * Called when the sheet is created. It initializes the listeners and values of the preferences.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initGeneralPreferences()
        // 8SIX
        initMoreOptions()
        setBottomEdge(binding.bottomSpace, activity)
        binding.settingsScrollView.checkHeightThen {
            val isScrollable =
                binding.settingsScrollView.height < binding.sortLayout.height +
                    binding.settingsScrollView.paddingTop + binding.settingsScrollView.paddingBottom
            // making the view gone somehow breaks the layout so lets make it invisible
            binding.pill.isInvisible = isScrollable
        }
    }

    private fun initGeneralPreferences() {
        binding.chapterFilterLayout.root.setCheckboxes(presenter.manga, presenter.preferences)
        checkIfFilterMatchesDefault(binding.chapterFilterLayout.root)
        binding.chapterFilterLayout.root.setOnCheckedChangeListener(::setFilters)

        binding.byChapterNumber.state = SortTextView.State.NONE
        binding.byUploadDate.state = SortTextView.State.NONE
        binding.bySource.state = SortTextView.State.NONE

        val sortItem =
            when (presenter.sortingOrder()) {
                Manga.CHAPTER_SORTING_NUMBER -> binding.byChapterNumber
                Manga.CHAPTER_SORTING_UPLOAD_DATE -> binding.byUploadDate
                else -> binding.bySource
            }

        sortItem.state =
            if (presenter.sortDescending()) {
                SortTextView.State.DESCENDING
            } else {
                SortTextView.State.ASCENDING
            }

        checkIfSortMatchesDefault()
        binding.byChapterNumber.setOnSortChangeListener(::sortChanged)
        binding.byUploadDate.setOnSortChangeListener(::sortChanged)
        binding.bySource.setOnSortChangeListener(::sortChanged)

        binding.hideTitles.isChecked = presenter.manga.hideChapterTitle(presenter.preferences)

        binding.setAsDefaultSort.setOnClickListener {
            presenter.setGlobalChapterSort(
                presenter.manga.sorting,
                presenter.manga.sortDescending,
            )
            binding.setAsDefaultSort.isInvisible = true
            binding.resetAsDefaultSort.isInvisible = true
        }

        binding.resetAsDefaultSort.setOnClickListener {
            presenter.resetSortingToDefault()

            binding.byChapterNumber.state = SortTextView.State.NONE
            binding.byUploadDate.state = SortTextView.State.NONE
            binding.bySource.state = SortTextView.State.NONE

            val sortItemNew =
                when (presenter.sortingOrder()) {
                    Manga.CHAPTER_SORTING_NUMBER -> binding.byChapterNumber
                    Manga.CHAPTER_SORTING_UPLOAD_DATE -> binding.byUploadDate
                    else -> binding.bySource
                }

            sortItemNew.state =
                if (presenter.sortDescending()) {
                    SortTextView.State.DESCENDING
                } else {
                    SortTextView.State.ASCENDING
                }
            binding.setAsDefaultSort.isInvisible = true
            binding.resetAsDefaultSort.isInvisible = true
        }
        setHideTitleListener()

        binding.chapterFilterLayout.setAsDefaultFilter.setOnClickListener {
            presenter.setGlobalChapterFilters(
                binding.chapterFilterLayout.showUnread.state,
                binding.chapterFilterLayout.showDownload.state,
                binding.chapterFilterLayout.showBookmark.state,
            )
            binding.chapterFilterLayout.setAsDefaultFilter.isInvisible = true
            binding.chapterFilterLayout.resetAsDefaultFilter.isInvisible = true
        }

        binding.chapterFilterLayout.resetAsDefaultFilter.setOnClickListener {
            presenter.resetFilterToDefault()

            binding.chapterFilterLayout.root.setCheckboxes(presenter.manga, presenter.preferences)
            binding.hideTitles.setOnCheckedChangeListener { _, _ -> }
            binding.hideTitles.isChecked = presenter.manga.hideChapterTitle(presenter.preferences)
            setHideTitleListener()
            binding.chapterFilterLayout.setAsDefaultFilter.isInvisible = true
            binding.chapterFilterLayout.resetAsDefaultFilter.isInvisible = true
        }
        binding.filterGroupsButton.isVisible = presenter.allChapterScanlators.size > 1

        binding.filterGroupsButton.setOnClickListener {
            val scanlators = presenter.allChapterScanlators.toList()
            val filteredScanlators =
                (
                    presenter.manga.filtered_scanlators
                        ?.let { ChapterUtil.getScanlators(it) }
                        ?.toMutableSet()
                        ?: mutableSetOf()
                )
            val preselected = scanlators.map { it in filteredScanlators }.toBooleanArray()
            var alertDialog: AlertDialog? = null
            activity
                .coverAlertDialog(controller.themeColors().accent)
                .setTitle(R.string.filter_groups)
                .setNegativeStateItems(scanlators, preselected) { _, pos, checked ->
                    if (checked) {
                        filteredScanlators.add(scanlators[pos])
                    } else {
                        filteredScanlators.remove(scanlators[pos])
                    }
                    alertDialog?.getButton(BUTTON_POSITIVE)?.isEnabled =
                        scanlators.size != filteredScanlators.size
                }.setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.filter) { _, _ ->
                    presenter.setScanlatorFilter(filteredScanlators)
                }.setNeutralButton(R.string.reset) { _, _ ->
                    presenter.setScanlatorFilter(emptySet())
                }.show()
                .apply {
                    alertDialog = this
                    setOnCancelListener { alertDialog = null }
                    setOnDismissListener { alertDialog = null }
                }
        }
    }

    // 8SIX -->

    /** Chapter and source options that used to live in the manga page's overflow menu. */
    private fun initMoreOptions() {
        val locked = presenter.isLockedFromSearch
        val multipleGroups = !locked && presenter.allChapterScanlators.size > 1

        binding.showHiddenSwitch.isVisible = !locked
        binding.showHiddenSwitch.isChecked = presenter.showBlacklisted
        binding.showHiddenSwitch.setOnCheckedChangeListener { _, _ -> presenter.toggleShowBlacklisted() }

        binding.smartMergeSwitch.isVisible = multipleGroups
        binding.smartMergeSwitch.isChecked = ChapterFilter.smartMergeEnabled(presenter.manga)
        binding.smartMergeSwitch.setOnCheckedChangeListener { _, _ -> controller.toggleSmartMerge() }

        val canSuggest =
            !locked &&
                presenter.source is CatalogueSource &&
                presenter.source.id != MERGED_SOURCE_ID &&
                presenter.source !is LocalSource
        binding.suggestionsSwitch.isVisible = canSuggest
        binding.suggestionsSwitch.isChecked = presenter.preferences.mangaSuggestions().get() != 0
        binding.suggestionsSwitch.setOnCheckedChangeListener { _, isChecked -> controller.setSuggestionsEnabled(isChecked) }

        binding.scanlatorsItem.isVisible = multipleGroups
        binding.scanlatorsItem.setOnClickListener {
            dismiss()
            controller.showScanlatorPriority()
        }
        binding.mergeItem.isVisible = controller.canMerge
        binding.mergeItem.setOnClickListener {
            dismiss()
            controller.startMerge()
        }
        binding.mergedSourcesItem.isVisible = controller.isMerged
        binding.mergedSourcesItem.setOnClickListener {
            dismiss()
            controller.showMergedSourcesDialog()
        }
        binding.migrateItem.isVisible = controller.canMigrate
        binding.migrateItem.text = activity.getString(R.string.migrate_, presenter.manga.seriesType(activity))
        binding.migrateItem.setOnClickListener {
            dismiss()
            controller.migrateManga()
        }
        binding.moreTitle.isVisible =
            listOf(
                binding.showHiddenSwitch,
                binding.smartMergeSwitch,
                binding.suggestionsSwitch,
                binding.scanlatorsItem,
                binding.mergeItem,
                binding.mergedSourcesItem,
                binding.migrateItem,
            ).any { it.isVisible }
    }
    // 8SIX <--

    private fun setHideTitleListener() {
        binding.hideTitles.setOnCheckedChangeListener { _, isChecked ->
            presenter.hideTitle(isChecked)
            checkIfFilterMatchesDefault(binding.chapterFilterLayout.root)
        }
    }

    private fun setFilters(filterLayout: ChapterFilterLayout) {
        presenter.setFilters(
            binding.chapterFilterLayout.showUnread.state,
            binding.chapterFilterLayout.showDownload.state,
            binding.chapterFilterLayout.showBookmark.state,
        )
        checkIfFilterMatchesDefault(filterLayout)
    }

    private fun checkIfFilterMatchesDefault(filterLayout: ChapterFilterLayout) {
        val matches = presenter.mangaFilterMatchesDefault()
        filterLayout.binding.setAsDefaultFilter.isInvisible = matches
        filterLayout.binding.resetAsDefaultFilter.isInvisible = matches
    }

    private fun checkIfSortMatchesDefault() {
        val matches = presenter.mangaSortMatchesDefault()
        binding.setAsDefaultSort.isInvisible = matches
        binding.resetAsDefaultSort.isInvisible = matches
    }

    private fun sortChanged(
        sortTextView: SortTextView,
        state: SortTextView.State,
    ) {
        if (sortTextView != binding.byChapterNumber) {
            binding.byChapterNumber.state = SortTextView.State.NONE
        }
        if (sortTextView != binding.byUploadDate) {
            binding.byUploadDate.state = SortTextView.State.NONE
        }
        if (sortTextView != binding.bySource) {
            binding.bySource.state = SortTextView.State.NONE
        }
        presenter.setSortOrder(
            when (sortTextView) {
                binding.byChapterNumber -> Manga.CHAPTER_SORTING_NUMBER
                binding.byUploadDate -> Manga.CHAPTER_SORTING_UPLOAD_DATE
                else -> Manga.CHAPTER_SORTING_SOURCE
            },
            state == SortTextView.State.DESCENDING,
        )
        checkIfSortMatchesDefault()
    }
}
