package eu.kanade.tachiyomi.ui.library.display

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.core.view.isVisible
import com.google.android.material.slider.Slider
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.databinding.LibraryDisplayLayoutBinding
import eu.kanade.tachiyomi.ui.library.LibraryItem
import eu.kanade.tachiyomi.util.bindToPreference
import eu.kanade.tachiyomi.util.lang.addBetaTag
import eu.kanade.tachiyomi.util.lang.withSubtitle
import eu.kanade.tachiyomi.util.system.bottomCutoutInset
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.isLandscape
import eu.kanade.tachiyomi.util.system.topCutoutInset
import eu.kanade.tachiyomi.util.view.checkHeightThen
import eu.kanade.tachiyomi.util.view.numberOfRowsForValue
import eu.kanade.tachiyomi.util.view.rowsForValue
import eu.kanade.tachiyomi.widget.BaseLibraryDisplayView
import kotlin.math.roundToInt

class LibraryDisplayView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
    ) : BaseLibraryDisplayView<LibraryDisplayLayoutBinding>(context, attrs) {
        var mainView: View? = null

        override fun inflateBinding() = LibraryDisplayLayoutBinding.bind(this)

        // 8SIX: say why the option is greyed out instead of leaving it unexplained
        private fun updateStaggeredGridText(uniformGrid: Boolean) {
            val label = context.getString(R.string.use_staggered_grid)
            binding.staggeredGrid.text =
                if (uniformGrid) {
                    label.withSubtitle(context, R.string.use_staggered_grid_needs_non_uniform)
                } else {
                    label.addBetaTag(context)
                }
        }

        override fun initGeneralPreferences() {
            // 8SIX: the compact grid's own option only shows with that layout
            binding.displayGroup.bindToPreference(preferences.libraryLayout()) {
                binding.compactGridAuthors.isVisible = preferences.libraryLayout().get() == LibraryItem.LAYOUT_COMPACT_GRID
            }
            binding.uniformGrid.bindToPreference(preferences.uniformGrid()) {
                binding.staggeredGrid.isEnabled = !it
                updateStaggeredGridText(it)
            }
            binding.outlineOnCovers.bindToPreference(preferences.outlineOnCovers())
            // 8SIX -->
            binding.compactGridAuthors.bindToPreference(preferences.compactGridAuthors())
            binding.compactGridAuthors.isVisible = preferences.libraryLayout().get() == LibraryItem.LAYOUT_COMPACT_GRID
            // 8SIX <--
            updateStaggeredGridText(preferences.uniformGrid().get())
            binding.staggeredGrid.isEnabled = !preferences.uniformGrid().get()
            binding.staggeredGrid.bindToPreference(preferences.useStaggeredGrid())
            binding.gridSeekbar.value = ((preferences.gridSize().get() + .5f) * 2f).roundToInt().toFloat()
            binding.resetGridSize.setOnClickListener {
                binding.gridSeekbar.value = 3f
            }

            binding.gridSeekbar.setLabelFormatter {
                val view = controller?.activity?.window?.decorView ?: mainView ?: this@LibraryDisplayView
                val mainText = (mainView ?: this@LibraryDisplayView).rowsForValue(it).toString()
                val mainOrientation =
                    context.getString(
                        if (context.isLandscape()) {
                            R.string.landscape
                        } else {
                            R.string.portrait
                        },
                    )
                val alt =
                    (
                        if (view.measuredHeight >= 720.dpToPx) {
                            view.measuredHeight - 72.dpToPx
                        } else {
                            view.measuredHeight
                        }
                    ) -
                        (view.rootWindowInsets?.topCutoutInset() ?: 0) -
                        (view.rootWindowInsets?.bottomCutoutInset() ?: 0)
                val altText = alt.numberOfRowsForValue(it).toString()
                val altOrientation =
                    context.getString(
                        if (context.isLandscape()) {
                            R.string.portrait
                        } else {
                            R.string.landscape
                        },
                    )
                "$mainOrientation: $mainText • $altOrientation: $altText"
            }
            binding.gridSeekbar.addOnChangeListener { _, value, fromUser ->
                if (!fromUser) {
                    preferences.gridSize().set((value / 2f) - .5f)
                }
                setGridText(value)
            }
            binding.gridSeekbar.addOnSliderTouchListener(
                object : Slider.OnSliderTouchListener {
                    override fun onStartTrackingTouch(slider: Slider) {}

                    override fun onStopTrackingTouch(slider: Slider) {
                        preferences.gridSize().set((slider.value / 2f) - .5f)
                        setGridText(slider.value)
                    }
                },
            )
        }

        override fun onFinishInflate() {
            super.onFinishInflate()
            checkHeightThen {
                setGridText(binding.gridSeekbar.value)
            }
        }

        private fun setGridText(progress: Float) {
            with(binding.gridSizeText) {
                val rows = (mainView ?: this@LibraryDisplayView).rowsForValue(progress)
                val titleText = context.getString(R.string.grid_size)
                val subtitleText = context.getString(R.string._per_row, rows)
                text = titleText.withSubtitle(context, subtitleText)
            }
        }
    }
