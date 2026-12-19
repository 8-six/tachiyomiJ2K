package eu.kanade.tachiyomi.extension

/** J2K's ExtensionUpdateJob decision on which pending updates to install without asking. */
object ExtensionAutoUpdate {
    /**
     * [canInstallSilently] is J2K's `canAutoInstallUpdates`: Android 12 or later, a running Shizuku or the private
     * installer. [canUpdate] tells whether one package can be replaced without a prompt, as only the app's own
     * installs can be. What is not installed here is left to the update notification.
     */
    fun plan(
        pending: List<AvailableExtension>,
        mode: ExtensionAutoUpdateMode,
        canInstallSilently: Boolean,
        isMetered: Boolean,
        canUpdate: (pkgName: String) -> Boolean,
    ): ExtensionAutoUpdatePlan {
        val updatable =
            if (mode == ExtensionAutoUpdateMode.NEVER || !canInstallSilently) {
                emptyList()
            } else {
                pending.filter { extension -> canUpdate(extension.pkgName) }
            }

        val isWaiting = updatable.isNotEmpty() && isMetered && mode == ExtensionAutoUpdateMode.UNMETERED_ONLY

        return ExtensionAutoUpdatePlan(
            install = if (isWaiting) emptyList() else updatable,
            isWaitingForUnmetered = isWaiting,
        )
    }
}
