package eu.kanade.tachiyomi.extension

/** User setting that turns the periodic extension update check on or off. */
interface ExtensionUpdateSettings {
    val isUpdateCheckEnabled: Boolean
}
