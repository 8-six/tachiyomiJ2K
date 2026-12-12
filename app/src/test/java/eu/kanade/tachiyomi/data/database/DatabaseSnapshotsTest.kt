package eu.kanade.tachiyomi.data.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DatabaseSnapshotsTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun setup(): Triple<File, File, File> {
        val snapshots = temp.newFolder("snapshots")
        val quarantine = File(temp.root, "quarantine")
        val db = File(temp.root, "tachiyomi.db").apply { writeText("damaged") }
        File(db.path + "-wal").writeText("damaged wal")
        return Triple(snapshots, quarantine, db)
    }

    @Test
    fun `the newest snapshot replaces a damaged database, which is kept aside`() {
        val (snapshots, quarantine, db) = setup()
        File(snapshots, "tachiyomi-100.db").writeText("old")
        File(snapshots, "tachiyomi-200.db").writeText("newest")
        File(snapshots, "partial.db.tmp").writeText("ignored")

        val used = DatabaseSnapshots.recoverFiles(snapshots, quarantine, db, now = 300)

        assertEquals(200L, used?.let(DatabaseSnapshots::timeOf))
        assertEquals("newest", db.readText())
        // The WAL of the damaged file must not be replayed onto the snapshot
        assertFalse(File(db.path + "-wal").exists())
        assertEquals("damaged", File(quarantine, "300-tachiyomi.db").readText())
        assertEquals("damaged wal", File(quarantine, "300-tachiyomi.db-wal").readText())
    }

    @Test
    fun `without a snapshot the damaged file is still kept, not deleted`() {
        val (snapshots, quarantine, db) = setup()
        assertNull(DatabaseSnapshots.recoverFiles(snapshots, quarantine, db, now = 1))
        assertFalse(db.exists())
        assertEquals("damaged", File(quarantine, "1-tachiyomi.db").readText())
    }

    @Test
    fun `only the newest damaged databases are kept`() {
        val (snapshots, quarantine, _) = setup()
        for (time in 1L..4L) {
            val db = File(temp.root, "tachiyomi.db").apply { writeText("damaged $time") }
            DatabaseSnapshots.recoverFiles(snapshots, quarantine, db, now = time)
        }
        val kept = quarantine.listFiles()!!.map { it.name.substringBefore('-') }.toSet()
        assertEquals(setOf("3", "4"), kept)
    }
}
