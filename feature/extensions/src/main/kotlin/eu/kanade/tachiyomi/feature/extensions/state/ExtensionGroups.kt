package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.ui.text.languageName
import java.util.Locale

private const val ALL_LANGUAGES = "all"
private const val OTHER_LANGUAGE = "other"

/**
 * The Extensions tab: what waits for the user ([updates], [untrusted] and [missing]), what is [installed] and what
 * each language still offers.
 */
@Immutable
data class ExtensionGroups(
    val updates: List<ExtensionInfo> = emptyList(),
    val untrusted: List<ExtensionInfo> = emptyList(),
    val missing: List<MissingSource> = emptyList(),
    val installed: List<ExtensionInfo> = emptyList(),
    val available: List<ExtensionLanguage> = emptyList(),
) {
    val pendingCount: Int get() = updates.size + untrusted.size + missing.size

    val isEmpty: Boolean get() = pendingCount == 0 && installed.isEmpty() && available.isEmpty()

    companion object {
        const val PENDING = "pending"
        const val INSTALLED = "installed"

        private val ByName: Comparator<ExtensionInfo> =
            compareBy { extension -> extension.name.lowercase(Locale.ROOT) }

        fun build(
            extensions: List<ExtensionInfo>,
            missing: List<MissingSource>,
            filter: ExtensionListFilter,
        ): ExtensionGroups {
            val byState =
                extensions
                    .filter(filter::accepts)
                    .groupBy { extension -> extension.state }

            val installed = byState[ExtensionState.INSTALLED].orEmpty() + byState[ExtensionState.OBSOLETE].orEmpty()

            return ExtensionGroups(
                updates = byState[ExtensionState.HAS_UPDATE].orEmpty().sortedWith(ByName),
                untrusted = byState[ExtensionState.UNTRUSTED].orEmpty().sortedWith(ByName),
                missing =
                    missing
                        .filter(filter::accepts)
                        .sortedBy { source -> source.name.lowercase(Locale.ROOT) },
                installed = installed.sortedWith(installedOrder(filter.order)),
                available =
                    byState[ExtensionState.AVAILABLE]
                        .orEmpty()
                        .groupBy { extension -> extension.lang.ifBlank { OTHER_LANGUAGE } }
                        .toSortedMap(languageOrder(filter))
                        .map { (lang, items) -> ExtensionLanguage(lang = lang, items = items.sortedWith(ByName)) },
            )
        }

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

        // The app's language leads, then the languages whose sources are on, and "Other" closes the list.
        private fun languageOrder(filter: ExtensionListFilter): Comparator<String> =
            compareBy<String> { lang ->
                when {
                    isLanguageOf(lang, filter.locale) -> LanguagePlace.OWN
                    lang == OTHER_LANGUAGE -> LanguagePlace.OTHER
                    lang == ALL_LANGUAGES -> LanguagePlace.ALL
                    lang in filter.firstLanguages -> LanguagePlace.READ
                    else -> LanguagePlace.REST
                }
            }.thenBy { lang -> languageName(lang, filter.locale) }
                .thenBy { lang -> lang }
    }
}

/** True for "pt" and "pt-BR" alike where [locale] is Portuguese. */
internal fun isLanguageOf(
    lang: String,
    locale: Locale,
): Boolean = lang.substringBefore('-') == locale.language
