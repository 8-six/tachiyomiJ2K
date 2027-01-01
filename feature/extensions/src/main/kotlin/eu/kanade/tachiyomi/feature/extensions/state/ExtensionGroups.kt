package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.ui.text.languageName
import java.util.Locale

private const val ALL_LANGUAGES = "all"
private const val OTHER_LANGUAGE = "other"

/**
 * The Extensions tab: what waits for the user ([untrusted] and [missing]), what is [installed], with the pinned ones
 * and then its [updates] first, and what each language still offers.
 */
@Immutable
data class ExtensionGroups(
    val untrusted: List<ExtensionInfo> = emptyList(),
    val missing: List<MissingSource> = emptyList(),
    val installed: List<ExtensionInfo> = emptyList(),
    val available: List<ExtensionLanguage> = emptyList(),
) {
    /** The installed ones with a new version. */
    val updates: List<ExtensionInfo> = installed.filter { extension -> extension.state == ExtensionState.HAS_UPDATE }

    val isPending: Boolean get() = untrusted.isNotEmpty() || missing.isNotEmpty()

    val isEmpty: Boolean get() = !isPending && installed.isEmpty() && available.isEmpty()

    companion object {
        // Those that ask for something first: a new version, then the ones no repository offers any more, as in J2K.
        private val OnDevice =
            listOf(ExtensionState.HAS_UPDATE, ExtensionState.OBSOLETE, ExtensionState.INSTALLED)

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

            val installed = OnDevice.flatMap { state -> byState[state].orEmpty() }

            return ExtensionGroups(
                untrusted = byState[ExtensionState.UNTRUSTED].orEmpty().sortedWith(ByName),
                missing =
                    missing
                        .filter(filter::accepts)
                        .sortedBy { source -> source.name.lowercase(Locale.ROOT) },
                installed = installed.sortedWith(installedOrder(filter)),
                available =
                    byState[ExtensionState.AVAILABLE]
                        .orEmpty()
                        .groupBy { extension -> extension.lang.ifBlank { OTHER_LANGUAGE } }
                        .toSortedMap(languageOrder(filter))
                        .map { (lang, items) -> ExtensionLanguage(lang = lang, items = items.sortedWith(ByName)) },
            )
        }

        private fun installedOrder(filter: ExtensionListFilter): Comparator<ExtensionInfo> {
            val byPin = compareByDescending<ExtensionInfo> { extension -> filter.choices.isPinned(extension) }
            val byNeed = compareBy<ExtensionInfo> { extension -> OnDevice.indexOf(extension.state) }

            val byOrder: Comparator<ExtensionInfo> =
                when (filter.order) {
                    InstalledOrder.NAME -> ByName
                    InstalledOrder.RECENTLY_UPDATED -> compareByDescending { extension -> extension.updatedAt }
                    InstalledOrder.RECENTLY_INSTALLED -> compareByDescending { extension -> extension.installedAt }
                    InstalledOrder.LANGUAGE -> compareBy { extension -> extension.lang }
                }

            return byPin.then(byNeed).then(byOrder).then(ByName)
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

/** The extension on the device with [id], as the list shows it. */
internal fun ExtensionGroups.onDevice(id: String): ExtensionInfo? =
    (untrusted + installed).firstOrNull { extension -> extension.id == id }
