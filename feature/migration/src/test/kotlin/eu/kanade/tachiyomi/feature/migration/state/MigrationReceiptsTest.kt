package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MigrationReceiptsTest {
    private val new = WorkKey(sourceId = 2L, path = "/new")
    private val receipt =
        MigrationReceipt(
            source = MigrationSide(key = WorkKey(sourceId = 1L, path = "/old"), title = "Obra"),
            destination = MigrationSide(key = new, title = "Obra"),
            mode = MigrationMode.MOVE,
        )

    @Test
    fun `only the new work's page gets the receipt`() {
        val receipts = MigrationReceipts().apply { record(receipt) }

        assertEquals(receipt, receipts.unreadOf(new))
        assertNull(receipts.unreadOf(receipt.source.key))
    }

    @Test
    fun `a read notice does not come back but its receipt still opens`() {
        val receipts = MigrationReceipts().apply { record(receipt) }

        receipts.markRead()

        assertNull(receipts.unreadOf(new))
        assertEquals(receipt, receipts.receiptOf(new))
    }

    @Test
    fun `the next migration is announced again`() {
        val receipts = MigrationReceipts().apply { record(receipt) }

        receipts.markRead()
        receipts.record(receipt)

        assertEquals(receipt, receipts.unreadOf(new))
    }
}
