package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.flow.Flow

/** How many extension repositories their page lists, again on every change. The app answers it from its catalog. */
fun interface SettingsExtensionStores {
    fun count(): Flow<Int>
}
