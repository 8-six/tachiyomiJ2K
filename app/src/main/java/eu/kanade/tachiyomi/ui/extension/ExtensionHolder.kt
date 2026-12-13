package eu.kanade.tachiyomi.ui.extension

import android.content.res.ColorStateList
import android.view.View
import android.view.ViewGroup
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.scale
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import coil.dispose
import coil.load
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.image.coil.CoverViewTarget
import eu.kanade.tachiyomi.databinding.ExtensionCardItemBinding
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.extension.model.InstalledExtensionsOrder
import eu.kanade.tachiyomi.extension.model.isNovelPlugin
import eu.kanade.tachiyomi.extension.util.ExtensionLoader
import eu.kanade.tachiyomi.ui.base.holder.BaseFlexibleViewHolder
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.timeSpanFromNow
import eu.kanade.tachiyomi.util.view.Motion
import eu.kanade.tachiyomi.util.view.applyStyle
import eu.kanade.tachiyomi.util.view.applyStyleFromAttr
import eu.kanade.tachiyomi.util.view.densityHeight
import eu.kanade.tachiyomi.util.view.densityVerticalPadding
import eu.kanade.tachiyomi.util.view.makeContainerShape
import java.util.Locale

class ExtensionHolder(
    view: View,
    val adapter: ExtensionAdapter,
) : BaseFlexibleViewHolder(view, adapter) {
    private val binding = ExtensionCardItemBinding.bind(view)

    init {
        // 8SIX: Settings → Appearance → Density
        binding.card.densityHeight(64, content = 40)
        binding.sourceImage.densityVerticalPadding(12)
        binding.extButton.setOnClickListener {
            adapter.buttonClickListener.onButtonClick(flexibleAdapterPosition)
        }
        binding.cancelButton.setOnClickListener {
            adapter.buttonClickListener.onCancelClick(flexibleAdapterPosition)
        }
        binding.webviewButton.setOnClickListener {
            adapter.buttonClickListener.onWebViewClick(flexibleAdapterPosition)
        }
        // 8SIX -->
        listOf(binding.installButton, binding.updateButton, binding.settingsButton).forEach {
            it.setOnClickListener { adapter.buttonClickListener.onButtonClick(flexibleAdapterPosition) }
        }
        // 8SIX <--
    }

    fun bind(item: ExtensionItem) {
        val extension = item.extension

        // Set source name

        val infoText = mutableListOf(extension.versionName)
        // 8SIX: LNReader plugins carry a Novel label
        if (extension.isNovelPlugin) infoText.add(itemView.context.getString(R.string.novel))
        binding.date.isVisible = false
        binding.extDivider.isVisible = false // 8SIX: icon actions need no separator
        if (extension is Extension.Installed && !extension.hasUpdate) {
            when (InstalledExtensionsOrder.fromValue(adapter.installedSortOrder)) {
                InstalledExtensionsOrder.RecentlyUpdated -> {
                    ExtensionLoader
                        .extensionUpdateDate(itemView.context, extension)
                        .takeUnless { it == 0L }
                        ?.let {
                            binding.date.isVisible = true
                            binding.date.text = itemView.context.timeSpanFromNow(R.string.updated_, it)
                            infoText.add("")
                        }
                }
                InstalledExtensionsOrder.RecentlyInstalled -> {
                    ExtensionLoader
                        .extensionInstallDate(itemView.context, extension)
                        .takeUnless { it == 0L }
                        ?.let {
                            binding.date.isVisible = true
                            binding.date.text =
                                itemView.context.timeSpanFromNow(
                                    if (extension.isShared) {
                                        R.string.installed_
                                    } else {
                                        R.string.added_
                                    },
                                    it,
                                )
                            infoText.add("")
                        }
                }
                else -> binding.date.isVisible = false
            }
        } else {
            binding.date.isVisible = false
        }
        binding.lang.isVisible = binding.date.isGone && extension !is Extension.Untrusted
        binding.extTitle.text =
            if (binding.date.isVisible) {
                buildSpannedString {
                    append(extension.name + " ")
                    color(binding.extTitle.context.getResourceColor(android.R.attr.textColorSecondary)) {
                        scale(0.75f) {
                            append(LocaleHelper.getDisplayName(extension.lang))
                        }
                    }
                }
            } else {
                extension.name
            }

        binding.version.text = infoText.joinToString(" • ")
        binding.lang.text = LocaleHelper.getDisplayName(extension.lang)
        binding.warning.text =
            when {
                (extension as? Extension.Installed)?.isObsolete == true ->
                    itemView.context.getString(R.string.orphaned)
                extension.isNsfw -> itemView.context.getString(R.string.nsfw_short)
                else -> ""
            }.uppercase(Locale.ROOT)
        binding.sourceImage.dispose()

        binding.sourceImage.imageTintList = null
        when (extension) {
            is Extension.Available ->
                binding.sourceImage.load(extension.iconUrl) {
                    target(CoverViewTarget(binding.sourceImage))
                }
            is Extension.Installed -> binding.sourceImage.load(extension.icon)
            is Extension.Untrusted -> {
                binding.sourceImage.imageTintList =
                    ColorStateList.valueOf(itemView.context.getResourceColor(R.attr.colorError))
                binding.sourceImage.setImageResource(R.drawable.ic_app_untrusted_24dp)
            }
        }
        bindButton(item, animate = false)
    }

    // 8SIX -->

    /**
     * Mihon-style actions: an icon button to install, update or open the settings, a progress ring
     * around the icon with a cancel button while installing, and text only for Trust and Retry.
     */
    fun bindButton(
        item: ExtensionItem,
        animate: Boolean = true,
    ) {
        val installStep = item.installStep
        if (installStep == InstallStep.Done) return
        val extension = item.extension
        val working = item.sessionProgress != null || (installStep != null && !installStep.isCompleted())
        bindProgress(item, working, animate)

        binding.cancelButton.isVisible = working
        binding.webviewButton.isVisible =
            !working &&
            extension is Extension.Available &&
            extension.sources.any { it.baseUrl.isNotBlank() }
        val idle = !working && installStep != InstallStep.Error && installStep != InstallStep.Installed
        binding.installButton.isVisible = idle && extension is Extension.Available
        binding.updateButton.isVisible = idle && extension is Extension.Installed && extension.hasUpdate
        binding.settingsButton.isVisible = idle && extension is Extension.Installed && !extension.hasUpdate
        if (binding.installButton.isVisible) {
            val label = itemView.context.getString(if (adapter.installPrivately) R.string.add else R.string.install)
            binding.installButton.contentDescription = label
            binding.installButton.tooltipText = label
        }

        with(binding.extButton) {
            isVisible =
                !working &&
                (installStep == InstallStep.Error || installStep == InstallStep.Installed || extension is Extension.Untrusted)
            if (!isVisible) return@with
            isEnabled = true
            isClickable = true
            when {
                installStep == InstallStep.Error -> {
                    applyStyleFromAttr(R.attr.materialButtonOutlinedStyle)
                    setText(R.string.retry)
                }
                installStep == InstallStep.Installed -> {
                    applyStyle(R.style.Widget_Tachiyomi_Button_TextButton)
                    setText(R.string.installed)
                    isEnabled = false
                    isClickable = false
                }
                else -> {
                    applyStyleFromAttr(R.attr.materialButtonOutlinedStyle)
                    setText(R.string.trust)
                }
            }
            updateLayoutParams { width = ViewGroup.LayoutParams.WRAP_CONTENT }
        }
    }

    /** Determinate while the installer reports progress, indeterminate while pending or installing. */
    private fun bindProgress(
        item: ExtensionItem,
        working: Boolean,
        animate: Boolean,
    ) {
        val ring = binding.installProgress
        val progress = item.sessionProgress
        val determinate = progress != null && progress in 1..99
        if (working) {
            if (ring.isIndeterminate == determinate) {
                // Material only allows switching modes while hidden
                ring.isVisible = false
                ring.isIndeterminate = !determinate
            }
            if (determinate) ring.setProgressCompat(progress!!, true)
            ring.isVisible = true
        } else {
            ring.isVisible = false
        }
        val scale = if (working) ICON_SCALE_WORKING else 1f
        if (!animate) {
            binding.sourceImage.animate().cancel()
            binding.sourceImage.scaleX = scale
            binding.sourceImage.scaleY = scale
        } else if (binding.sourceImage.scaleX != scale) {
            binding.sourceImage
                .animate()
                .scaleX(scale)
                .scaleY(scale)
                .setDuration(Motion.SHORT3)
                .start()
        }
    }
    // 8SIX <--

    fun setCorners(
        top: Boolean,
        bottom: Boolean,
    ) {
        binding.extCard.shapeAppearanceModel = binding.extCard.makeContainerShape(top, bottom)
    }

    private companion object {
        // 8SIX: the icon shrinks inside the progress ring, as in Mihon
        const val ICON_SCALE_WORKING = 0.75f
    }
}
