package eu.kanade.tachiyomi.data.backup

import eu.kanade.tachiyomi.core.backup.BackupConst
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.io.OutputStream

class AutomaticBackupWriterTest {
    private val folder = FakeBackupFolder()
    private val flags = mutableListOf<Int>()

    @Test
    fun `keeps the newest slots minus one backups, then writes a full automatic backup`() =
        runTest {
            folder.files +=
                mapOf(
                    "eu.kanade.tachiyomi_2026-12-15_10-00.tachibk" to "a",
                    "eu.kanade.tachiyomi_2026-12-17_10-00.tachibk" to "b",
                    "eu.kanade.tachiyomi_2026-12-16_10-00.proto.gz" to "c",
                    "notes.txt" to "keep",
                )
            val writer = AutomaticBackupWriter { output, written -> write(output, written) }

            val result = writer.run(folder = folder, slots = 2, fileName = NEW)

            assertTrue(result.isSuccess)
            assertEquals(
                setOf("eu.kanade.tachiyomi_2026-12-17_10-00.tachibk", "notes.txt", NEW),
                folder.files.keys,
            )
            assertEquals("backup", folder.files.getValue(NEW))
            assertEquals(listOf(BackupConst.BACKUP_ALL), flags)
        }

    @Test
    fun `one slot keeps only the new backup`() =
        runTest {
            folder.files += "eu.kanade.tachiyomi_2026-12-17_10-00.tachibk" to "old"
            val writer = AutomaticBackupWriter { output, written -> write(output, written) }

            writer.run(folder = folder, slots = 1, fileName = NEW)

            assertEquals(setOf(NEW), folder.files.keys)
        }

    @Test
    fun `a failed write leaves no half-written file behind`() =
        runTest {
            val writer = AutomaticBackupWriter { _, _ -> Result.failure(IOException("disk full")) }

            val result = writer.run(folder = folder, slots = 2, fileName = NEW)

            assertTrue(result.isFailure)
            assertTrue(folder.files.isEmpty())
        }

    @Test
    fun `backups that the system stops do not push the good one out`() =
        runTest {
            val good = "eu.kanade.tachiyomi_2026-12-17_10-00.tachibk"

            folder.files += good to "good"
            val writer = AutomaticBackupWriter { _, _ -> throw CancellationException("stopped") }

            for (day in listOf("18", "19")) {
                val name = "eu.kanade.tachiyomi_2026-12-${day}_10-00.tachibk"

                launch { writer.run(folder = folder, slots = 2, fileName = name) }.join()
            }

            assertEquals(mapOf(good to "good"), folder.files.toMap())
        }

    @Test
    fun `a failed write keeps the only backup there is`() =
        runTest {
            folder.files += "eu.kanade.tachiyomi_2026-12-17_10-00.tachibk" to "good"
            val writer = AutomaticBackupWriter { _, _ -> Result.failure(IOException("disk full")) }

            writer.run(folder = folder, slots = 1, fileName = NEW)

            assertEquals(setOf("eu.kanade.tachiyomi_2026-12-17_10-00.tachibk"), folder.files.keys)
        }

    private fun write(
        output: OutputStream,
        written: Int,
    ): Result<Unit> {
        flags += written
        output.use { stream -> stream.write("backup".toByteArray()) }

        return Result.success(Unit)
    }

    private companion object {
        const val NEW = "eu.kanade.tachiyomi_2026-12-18_10-00.tachibk"
    }
}
