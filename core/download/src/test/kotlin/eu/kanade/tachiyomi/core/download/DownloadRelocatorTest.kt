package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadRelocatorTest {
    private val layout = DownloadLayout()
    private val index = DownloadIndex()

    @Test
    fun `downloadedChapterPaths finds directory and cbz artifacts and ignores missing and temporary directories`() {
        val storage = FakeDownloadStorage()
        val work = testWork()
        val directoryChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val archiveChapter = DownloadChapter(path = "/2", title = "Chapter 2")
        val missingChapter = DownloadChapter(path = "/3", title = "Chapter 3")
        val temporaryChapter = DownloadChapter(path = "/4", title = "Chapter 4")
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.createDirectories(layout.chapterDir(work = work, chapter = directoryChapter))
        storage.writeBytes(layout.chapterArchive(work = work, chapter = archiveChapter), byteArrayOf(1, 2))
        storage.createDirectories(layout.tempDir(work = work, chapter = temporaryChapter))
        storage.writeBytes(layout.tempArchive(work = work, chapter = temporaryChapter), byteArrayOf(3))

        val paths =
            relocator.downloadedChapterPaths(
                work = work,
                chapters = listOf(directoryChapter, archiveChapter, missingChapter, temporaryChapter),
            )

        assertEquals(setOf("/1", "/2"), paths)
    }

    @Test
    fun `move relocates directory artifact and index leaving other chapters untouched`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceDir = layout.chapterDir(work = source, chapter = sourceChapter)
        val destinationDir = layout.chapterDir(work = destination, chapter = destinationChapter)
        val otherDir = layout.workDir(source).child("Other")
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceDir.child("001.jpg"), byteArrayOf(1, 2))
        storage.createDirectories(otherDir)
        index.addChapter(source, "Chapter 1")
        index.addChapter(source, "Other")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = false,
            )

        assertEquals(DownloadRelocation(reassociated = 1), result)
        assertFalse(storage.exists(sourceDir))
        assertArrayEquals(byteArrayOf(1, 2), storage.readBytes(destinationDir.child("001.jpg")))
        assertTrue(storage.exists(otherDir))
        assertTrue(index.snapshot().getValue(destination.key).contains("chapter 1"))
        assertFalse(index.snapshot().getValue(source.key).contains("chapter 1"))
        assertTrue(index.snapshot().getValue(source.key).contains("other"))
    }

    @Test
    fun `move relocates cbz archive`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceArchive = layout.chapterArchive(work = source, chapter = sourceChapter)
        val destinationArchive = layout.chapterArchive(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceArchive, byteArrayOf(4, 5, 6))
        index.addChapter(source, "Chapter 1")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = false,
            )

        assertEquals(DownloadRelocation(reassociated = 1), result)
        assertFalse(storage.exists(sourceArchive))
        assertArrayEquals(byteArrayOf(4, 5, 6), storage.readBytes(destinationArchive))
        assertTrue(index.snapshot().getValue(destination.key).contains("chapter 1"))
        assertFalse(index.snapshot().getValue(source.key).contains("chapter 1"))
    }

    @Test
    fun `copy keeps directory artifact and copies nested contents`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceDir = layout.chapterDir(work = source, chapter = sourceChapter)
        val destinationDir = layout.chapterDir(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceDir.child("001.jpg"), byteArrayOf(1, 2))
        storage.writeBytes(sourceDir.child("extras").child("002.jpg"), byteArrayOf(3, 4))
        index.addChapter(source, "Chapter 1")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = true,
            )

        assertEquals(DownloadRelocation(reassociated = 1), result)
        assertArrayEquals(byteArrayOf(1, 2), storage.readBytes(sourceDir.child("001.jpg")))
        assertArrayEquals(byteArrayOf(3, 4), storage.readBytes(sourceDir.child("extras").child("002.jpg")))
        assertArrayEquals(byteArrayOf(1, 2), storage.readBytes(destinationDir.child("001.jpg")))
        assertArrayEquals(byteArrayOf(3, 4), storage.readBytes(destinationDir.child("extras").child("002.jpg")))
        assertTrue(index.snapshot().getValue(source.key).contains("chapter 1"))
        assertTrue(index.snapshot().getValue(destination.key).contains("chapter 1"))
    }

    @Test
    fun `copy keeps cbz archive and copies bytes`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceArchive = layout.chapterArchive(work = source, chapter = sourceChapter)
        val destinationArchive = layout.chapterArchive(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceArchive, byteArrayOf(7, 8))
        index.addChapter(source, "Chapter 1")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = true,
            )

        assertEquals(DownloadRelocation(reassociated = 1), result)
        assertArrayEquals(byteArrayOf(7, 8), storage.readBytes(sourceArchive))
        assertArrayEquals(byteArrayOf(7, 8), storage.readBytes(destinationArchive))
        assertTrue(index.snapshot().getValue(source.key).contains("chapter 1"))
        assertTrue(index.snapshot().getValue(destination.key).contains("chapter 1"))
    }

    @Test
    fun `move keeps existing destination artifact and removes source`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceDir = layout.chapterDir(work = source, chapter = sourceChapter)
        val destinationDir = layout.chapterDir(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceDir.child("001.jpg"), byteArrayOf(1))
        storage.writeBytes(destinationDir.child("001.jpg"), byteArrayOf(9))
        index.addChapter(source, "Chapter 1")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = false,
            )

        assertEquals(DownloadRelocation(existing = 1), result)
        assertArrayEquals(byteArrayOf(9), storage.readBytes(destinationDir.child("001.jpg")))
        assertFalse(storage.exists(sourceDir))
        assertTrue(index.snapshot().getValue(destination.key).contains("chapter 1"))
        assertFalse(index.snapshot().getValue(source.key).contains("chapter 1"))
    }

    @Test
    fun `copy keeps existing destination artifact and source`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceDir = layout.chapterDir(work = source, chapter = sourceChapter)
        val destinationDir = layout.chapterDir(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceDir.child("001.jpg"), byteArrayOf(1))
        storage.writeBytes(destinationDir.child("001.jpg"), byteArrayOf(9))
        index.addChapter(source, "Chapter 1")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = true,
            )

        assertEquals(DownloadRelocation(existing = 1), result)
        assertArrayEquals(byteArrayOf(9), storage.readBytes(destinationDir.child("001.jpg")))
        assertArrayEquals(byteArrayOf(1), storage.readBytes(sourceDir.child("001.jpg")))
        assertTrue(index.snapshot().getValue(source.key).contains("chapter 1"))
        assertTrue(index.snapshot().getValue(destination.key).contains("chapter 1"))
    }

    @Test
    fun `missing source artifact is counted and index is untouched`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = false,
            )

        assertEquals(DownloadRelocation(missing = 1), result)
        assertFalse(index.snapshot().containsKey(destination.key))
        assertFalse(storage.exists(layout.chapterDir(work = destination, chapter = destinationChapter)))
    }

    @Test
    fun `failed move keeps source artifact and index intact`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceDir = layout.chapterDir(work = source, chapter = sourceChapter)
        val destinationDir = layout.chapterDir(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceDir.child("001.jpg"), byteArrayOf(1))
        index.addChapter(source, "Chapter 1")
        storage.isNextMoveFailing = true

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = false,
            )

        assertEquals(DownloadRelocation(failed = 1), result)
        assertArrayEquals(byteArrayOf(1), storage.readBytes(sourceDir.child("001.jpg")))
        assertFalse(storage.exists(destinationDir))
        assertTrue(index.snapshot().getValue(source.key).contains("chapter 1"))
        assertFalse(index.snapshot().containsKey(destination.key))
    }

    @Test
    fun `failed copy removes partial destination and keeps source artifact`() {
        val storage = FakeDownloadStorage(capacityBytes = 10L)
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val sourceDir = layout.chapterDir(work = source, chapter = sourceChapter)
        val destinationDir = layout.chapterDir(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceDir.child("001.jpg"), byteArrayOf(1, 2, 3))
        storage.writeBytes(sourceDir.child("002.jpg"), byteArrayOf(4, 5, 6))
        index.addChapter(source, "Chapter 1")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = true,
            )

        assertEquals(DownloadRelocation(failed = 1), result)
        assertArrayEquals(byteArrayOf(1, 2, 3), storage.readBytes(sourceDir.child("001.jpg")))
        assertArrayEquals(byteArrayOf(4, 5, 6), storage.readBytes(sourceDir.child("002.jpg")))
        assertFalse(storage.exists(destinationDir))
        assertTrue(index.snapshot().getValue(source.key).contains("chapter 1"))
        assertFalse(index.snapshot().containsKey(destination.key))
    }

    @Test
    fun `renamed destination chapter lands under destination chapter directory name`() {
        val storage = FakeDownloadStorage()
        val source = testWork(path = "/source", title = "Source")
        val destination = testWork(path = "/destination", title = "Destination")
        val sourceChapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val destinationChapter = DownloadChapter(path = "/1", title = "Renamed Chapter")
        val sourceDir = layout.chapterDir(work = source, chapter = sourceChapter)
        val destinationDir = layout.chapterDir(work = destination, chapter = destinationChapter)
        val relocator = DownloadRelocator(storage = storage, layout = layout, index = index)

        storage.writeBytes(sourceDir.child("001.jpg"), byteArrayOf(1))
        index.addChapter(source, "Chapter 1")

        val result =
            relocator.relocate(
                source = source,
                destination = destination,
                chapters = listOf(DownloadChapterMove(source = sourceChapter, destination = destinationChapter)),
                keepSource = false,
            )

        assertEquals(DownloadRelocation(reassociated = 1), result)
        assertArrayEquals(byteArrayOf(1), storage.readBytes(destinationDir.child("001.jpg")))
        assertFalse(storage.exists(layout.chapterDir(work = destination, chapter = sourceChapter)))
        assertTrue(index.snapshot().getValue(destination.key).contains("renamed chapter"))
    }
}
