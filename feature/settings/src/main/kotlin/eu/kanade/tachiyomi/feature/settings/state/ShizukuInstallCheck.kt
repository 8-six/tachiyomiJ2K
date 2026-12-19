package eu.kanade.tachiyomi.feature.settings.state

/** Whether Shizuku or Sui is on the device. The app answers it from its Shizuku bridge. */
fun interface ShizukuInstallCheck {
    fun isInstalled(): Boolean
}
