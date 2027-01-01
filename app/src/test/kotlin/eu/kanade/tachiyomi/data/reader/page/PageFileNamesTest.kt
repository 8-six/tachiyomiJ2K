package eu.kanade.tachiyomi.data.reader.page

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PageFileNamesTest {
    @Test
    fun `a single page is named after the work, the chapter and its number`() {
        val name =
            fileName(workTitle = "Dandadan", chapterTitle = "Chapter 12", pageNumbers = listOf(3), extension = "png")

        assertEquals("Dandadan - Chapter 12 - 3.png", name)
    }

    @Test
    fun `joined pages list both numbers in reading order`() {
        val name = fileName(workTitle = "Dandadan", chapterTitle = "Chapter 12", pageNumbers = listOf(5, 4))

        assertEquals("Dandadan - Chapter 12 - 5-4.jpg", name)
    }

    @Test
    fun `a novel illustration has no chapter in its name`() {
        val name = fileName(workTitle = "Overlord", chapterTitle = "", pageNumbers = listOf(1))

        assertEquals("Overlord - 1.jpg", name)
    }

    @Test
    fun `characters a file name cannot hold become underscores`() {
        val name = fileName(workTitle = "Re:Zero?", chapterTitle = "Vol. 1 / Ch. 2", pageNumbers = listOf(1))

        assertEquals("Re_Zero_ - Vol. 1 _ Ch. 2 - 1.jpg", name)
    }

    @Test
    fun `the title part stops at 225 characters so the page number still fits`() {
        val name = fileName(workTitle = "W".repeat(300), chapterTitle = "Chapter 1", pageNumbers = listOf(10))

        assertEquals("W".repeat(225) + " - 10.jpg", name)
    }

    @Test
    fun `pages go to the app folder, or to a folder per work when that is on`() {
        val shared = picturesFolder(workTitle = "Blame!", isFolderPerWork = false)
        val perWork = picturesFolder(workTitle = "Who? What: Where", isFolderPerWork = true)

        assertEquals("Pictures/Tachi", shared)
        assertEquals("Pictures/Tachi/Who_ What_ Where", perWork)
    }

    private fun fileName(
        workTitle: String,
        chapterTitle: String,
        pageNumbers: List<Int>,
        extension: String = "jpg",
    ): String =
        PageFileNames.fileName(
            workTitle = workTitle,
            chapterTitle = chapterTitle,
            pageNumbers = pageNumbers,
            extension = extension,
        )

    private fun picturesFolder(
        workTitle: String,
        isFolderPerWork: Boolean,
    ): String =
        PageFileNames.picturesFolder(
            picturesDirectory = "Pictures",
            appName = "Tachi",
            workTitle = workTitle,
            isFolderPerWork = isFolderPerWork,
        )
}
