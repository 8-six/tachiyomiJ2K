package eu.kanade.tachiyomi.ui.more

import android.app.Dialog
import android.content.res.ColorStateList
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.updateLayoutParams
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.BuildInfo
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.data.preference.toggle
import eu.kanade.tachiyomi.databinding.TachiOverflowLayoutBinding
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.lang.addBetaTag
import eu.kanade.tachiyomi.util.lang.withSubtitle
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.end
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.isLTR
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.view.Motion
import uy.kohesive.injekt.injectLazy

class OverflowDialog(
    activity: MainActivity,
) : Dialog(activity, R.style.OverflowDialogTheme) {
    val binding = TachiOverflowLayoutBinding.inflate(activity.layoutInflater, null, false)
    val preferences: PreferencesHelper by injectLazy()

    init {
        setContentView(binding.root)

        binding.overflowCardView.backgroundTintList =
            ColorStateList.valueOf(
                ColorUtils.blendARGB(
                    activity.getResourceColor(R.attr.background),
                    activity.getResourceColor(R.attr.colorPrimary),
                    0.075f,
                ),
            )
        binding.touchOutside.setOnClickListener {
            cancel()
        }
        val incogText = context.getString(R.string.incognito_mode)
        with(binding.incognitoModeItem) {
            val titleText =
                context.getString(
                    if (preferences.incognitoMode().get()) {
                        R.string.turn_off_
                    } else {
                        R.string.turn_on_
                    },
                    incogText,
                )
            val subtitleText = context.getString(R.string.pauses_reading_history)
            text = titleText.withSubtitle(context, subtitleText)
            setIcon(
                if (preferences.incognitoMode().get()) {
                    R.drawable.ic_incognito_24dp
                } else {
                    R.drawable.ic_glasses_24dp
                },
            )
            setOnClickListener {
                preferences.incognitoMode().toggle()
                val incog = preferences.incognitoMode().get()
                val newTitle =
                    context.getString(
                        if (incog) {
                            R.string.turn_off_
                        } else {
                            R.string.turn_on_
                        },
                        incogText,
                    )
                text = newTitle.withSubtitle(context, subtitleText)
                val drawable =
                    AnimatedVectorDrawableCompat.create(
                        context,
                        if (incog) {
                            R.drawable.anim_read_to_incog
                        } else {
                            R.drawable.anim_incog_to_read
                        },
                    )
                setIcon(drawable)
                (getIcon() as? AnimatedVectorDrawableCompat)?.start()
            }
        }
        binding.settingsItem.setOnClickListener {
            activity.showSettings()
            dismiss()
        }

        binding.helpItem.setOnClickListener {
            activity.openInBrowser(URL_HELP)
            dismiss()
        }

        // 8SIX -->
        val vName =
            if (BuildInfo.isNightly) {
                "Nightly · " + BuildInfo.commitSha
            } else {
                "v${BuildConfig.VERSION_NAME}".substringBefore("-") + " · " + BuildInfo.commitSha
            }
        // 8SIX <--
        val newVName =
            buildSpannedString {
                color(context.getResourceColor(android.R.attr.textColorSecondary)) {
                    append(vName)
                }
                if (BuildConfig.BETA) {
                    append("".addBetaTag(context, false))
                }
            }

        binding.aboutItem.text = context.getString(R.string.about).withSubtitle(newVName)

        binding.aboutItem.setOnClickListener {
            activity.showAbout()
            dismiss()
        }

        binding.statsItem.setOnClickListener {
            activity.showStats()
            dismiss()
        }

        val insets = activity.cachedSystemInsets
        binding.overflowCardView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = activity.toolbarHeight - 2.dpToPx + insets.top
            marginEnd = 14.dpToPx + insets.end(context.resources.isLTR)
        }
        window?.let { window ->
            window.decorView.fitsSystemWindows = false
            val wic = WindowInsetsControllerCompat(window, window.decorView)
            WindowCompat.setDecorFitsSystemWindows(window, false)
            wic.isAppearanceLightStatusBars = false
            wic.isAppearanceLightNavigationBars = false
        }
    }

    // 8SIX -->
    private var closing = false

    override fun onStart() {
        super.onStart()
        val card = binding.overflowCardView
        card.alpha = 0f
        card.doOnPreDraw {
            card.pivotX = if (card.resources.isLTR) card.width.toFloat() else 0f
            card.pivotY = 0f
            card.scaleX = 0.9f
            card.scaleY = 0.9f
            card
                .animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(Motion.SHORT4)
                .setInterpolator(Motion.emphasizedDecelerate)
                .withLayer()
                .start()
        }
        animateBackdrop(show = true)
    }

    private val targetDim by lazy { window?.attributes?.dimAmount ?: 0.45f }
    private val targetBlur by lazy { 10.dpToPx }
    private var backdropAnimator: android.animation.ValueAnimator? = null

    /**
     * Fades the dim and the blur behind the window in step with the card, instead of the blur snapping on (or off) in
     * one frame, which read as a flicker. Only the window's attributes change; nothing is redrawn but the backdrop.
     */
    private fun animateBackdrop(show: Boolean) {
        val window = window ?: return
        val dim = targetDim
        val blur = targetBlur
        val crossWindowBlur =
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                window.windowManager.isCrossWindowBlurEnabled
        backdropAnimator?.cancel()
        val from = if (show) 0f else (backdropAnimator?.animatedValue as? Float ?: 1f)
        backdropAnimator =
            android.animation.ValueAnimator.ofFloat(from, if (show) 1f else 0f).apply {
                duration = if (show) Motion.SHORT4 else Motion.SHORT3
                interpolator = if (show) Motion.emphasizedDecelerate else Motion.emphasizedAccelerate
                addUpdateListener {
                    val progress = it.animatedValue as Float
                    val attributes = window.attributes
                    attributes.dimAmount = dim * progress
                    if (crossWindowBlur && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        attributes.blurBehindRadius = (blur * progress).toInt()
                    }
                    window.attributes = attributes
                }
                start()
            }
    }

    /** Fades the card out on the GPU layer it is drawn on, then closes the window. */
    override fun dismiss() {
        if (closing) return
        if (!isShowing || window?.decorView?.isAttachedToWindow != true) {
            super.dismiss()
            return
        }
        closing = true
        binding.overflowCardView
            .animate()
            .alpha(0f)
            .setDuration(120)
            .withLayer()
            .withEndAction { dismissNow() }
            .start()
        animateBackdrop(show = false)
    }

    /** For when the activity goes away and the window has to close right away. */
    fun dismissNow() {
        binding.overflowCardView.animate().cancel()
        backdropAnimator?.cancel()
        closing = true
        super.dismiss()
    }
    // 8SIX <--

    private companion object {
        private const val URL_HELP = "https://mihon.app/docs/guides/troubleshooting/"
    }
}
