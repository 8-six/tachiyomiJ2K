package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension

class FakeExtensionUpdateNotifier(
    private val isAllowed: Boolean = true,
) : ExtensionUpdateNotifier {
    val notified = mutableListOf<List<AvailableExtension>>()

    override fun notify(updates: List<AvailableExtension>): Boolean {
        notified += updates

        return isAllowed
    }
}
