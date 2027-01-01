package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * What the user chose for what is installed: the sources left out of Browse and the ones kept on top, by source id, and
 * the extensions whose reading leaves no history, by extension id.
 */
@Immutable
data class ExtensionChoices(
    val hiddenSources: Set<String> = emptySet(),
    val pinnedSources: Set<String> = emptySet(),
    val incognito: Set<String> = emptySet(),
)

internal fun ExtensionChoices.isShown(source: ExtensionSourceInfo): Boolean = source.id.toString() !in hiddenSources

internal fun ExtensionChoices.isPinned(extension: ExtensionInfo): Boolean =
    extension.sources.any { source -> source.id.toString() in pinnedSources }

internal fun ExtensionChoices.isIncognito(extension: ExtensionInfo): Boolean = extension.id in incognito

/** The source a press on the extension opens: of the ones shown, the one in the language of the app. */
internal fun ExtensionChoices.sourceToOpen(
    extension: ExtensionInfo,
    locale: Locale,
): ExtensionSourceInfo? {
    val offered = extension.sources.filter { source -> isShown(source) }.ifEmpty { extension.sources }

    return offered.firstOrNull { source -> isLanguageOf(source.lang, locale) } ?: offered.firstOrNull()
}
