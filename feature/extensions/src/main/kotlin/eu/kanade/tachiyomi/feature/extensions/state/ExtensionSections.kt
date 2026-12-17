package eu.kanade.tachiyomi.feature.extensions.state

import java.util.Locale

private const val ALL_LANGUAGES = "all"
private const val OTHER_LANGUAGE = "other"

/**
 * J2K's `ExtensionBottomPresenter.toItems`: updates first, then installed and untrusted, then the available
 * extensions of the enabled languages. Installed ones show whatever their language, and NSFW ones only while the
 * setting allows them.
 */
internal object ExtensionSections {
    private val ByName: Comparator<ExtensionInfo> =
        compareBy { extension -> extension.name.lowercase(Locale.ROOT) }

    // "All" leads and "Other" closes the list, as J2K places the multi-language and unknown groups.
    private val LanguageOrder: Comparator<String> =
        compareBy<String> { lang ->
            when (lang) {
                ALL_LANGUAGES -> 0
                "", OTHER_LANGUAGE -> 2
                else -> 1
            }
        }.thenBy { lang -> lang }

    fun build(
        extensions: List<ExtensionInfo>,
        filter: ExtensionListFilter,
    ): List<ExtensionSection> {
        val visible = extensions.filter { extension -> isVisible(extension = extension, filter = filter) }
        val byState = visible.groupBy { extension -> extension.state }
        val sections = mutableListOf<ExtensionSection>()

        byState[ExtensionState.HAS_UPDATE]?.let { updates ->
            sections += ExtensionSection.Updates(updates.sortedWith(ByName))
        }

        val installed = byState[ExtensionState.INSTALLED].orEmpty() + byState[ExtensionState.OBSOLETE].orEmpty()
        val untrusted = byState[ExtensionState.UNTRUSTED].orEmpty()

        if (installed.isNotEmpty() || untrusted.isNotEmpty()) {
            sections +=
                ExtensionSection.Installed(
                    items = installed.sortedWith(installedOrder(filter.order)) + untrusted.sortedWith(ByName),
                    order = filter.order,
                )
        }

        sections +=
            byState[ExtensionState.AVAILABLE]
                .orEmpty()
                .filter { extension -> extension.lang in filter.enabledLanguages }
                .groupBy { extension -> extension.lang }
                .toSortedMap(LanguageOrder)
                .map { (lang, items) -> ExtensionSection.Available(lang = lang, items = items.sortedWith(ByName)) }

        return sections
    }

    private fun isVisible(
        extension: ExtensionInfo,
        filter: ExtensionListFilter,
    ): Boolean =
        filter.kind.accepts(extension.kind) &&
            (filter.isShowingNsfw || !extension.isNsfw) &&
            (filter.query.isBlank() || extension.name.contains(filter.query.trim(), ignoreCase = true))

    // Obsolete ones first, as in J2K, so an extension no repository offers any more is not missed.
    private fun installedOrder(order: InstalledOrder): Comparator<ExtensionInfo> {
        val obsoleteFirst = compareBy<ExtensionInfo> { extension -> extension.state != ExtensionState.OBSOLETE }

        val byOrder: Comparator<ExtensionInfo> =
            when (order) {
                InstalledOrder.NAME -> ByName
                InstalledOrder.RECENTLY_UPDATED -> compareByDescending { extension -> extension.updatedAt }
                InstalledOrder.RECENTLY_INSTALLED -> compareByDescending { extension -> extension.installedAt }
                InstalledOrder.LANGUAGE -> compareBy { extension -> extension.lang }
            }

        return obsoleteFirst.then(byOrder).then(ByName)
    }
}
