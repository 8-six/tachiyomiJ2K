package eu.kanade.tachiyomi.feature.extensions.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The [ExtensionChoices] in J2K's keys, which Browse, the searches and the history read too. */
internal class ExtensionChoicesStore(
    preferences: Preferences,
) {
    private val hidden = preferences.hiddenSources()
    private val pinned = preferences.pinnedCatalogues()
    private val incognito = preferences.incognitoExtensions()

    val changes: Flow<ExtensionChoices> =
        combine(
            flow = hidden.changes(),
            flow2 = pinned.changes(),
            flow3 = incognito.changes(),
            transform = ::ExtensionChoices,
        )

    fun set(choice: ExtensionsEvent.Choice) {
        when (choice) {
            is ExtensionsEvent.SourcesShown -> {
                hidden.change(keys = choice.sources.keys(), isIn = !choice.isShown)
            }

            // A pin follows the sources that are shown, and leaving the top leaves none of them there.
            is ExtensionsEvent.PinToggled -> {
                val sources = choice.extension.sources
                val shown = sources.filter { source -> source.id.toString() !in hidden.get() }.ifEmpty { sources }

                pinned.change(keys = (if (choice.isPinned) shown else sources).keys(), isIn = choice.isPinned)
            }

            is ExtensionsEvent.IncognitoToggled -> {
                incognito.change(keys = setOf(choice.extension.id), isIn = choice.isIncognito)
            }
        }
    }

    private fun List<ExtensionSourceInfo>.keys(): Set<String> = mapTo(mutableSetOf()) { source -> source.id.toString() }

    private fun Preference<Set<String>>.change(
        keys: Set<String>,
        isIn: Boolean,
    ) {
        set(if (isIn) get() + keys else get() - keys)
    }
}
