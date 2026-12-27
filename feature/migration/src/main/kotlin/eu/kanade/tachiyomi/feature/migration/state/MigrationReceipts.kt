package eu.kanade.tachiyomi.feature.migration.state

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Hands the last migration's receipt from the sheet that made it to the page of the new work, which shows it once and
 * opens it on demand. Kept while the app runs; used on the main thread only.
 */
@Inject
@SingleIn(AppScope::class)
class MigrationReceipts {
    private var latest: MigrationReceipt? = null
    private var isShown = false

    fun record(receipt: MigrationReceipt) {
        latest = receipt
        isShown = false
    }

    fun receiptOf(work: WorkKey): MigrationReceipt? = latest?.takeIf { receipt -> receipt.destination.key == work }

    /** The receipt of [work] while its notice has not been read. */
    fun unreadOf(work: WorkKey): MigrationReceipt? = receiptOf(work).takeUnless { isShown }

    fun markRead() {
        isShown = true
    }
}
