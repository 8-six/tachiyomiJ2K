package eu.kanade.tachiyomi.locale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private const val RESOURCES = "src/main/res"

class StringNamesTest {
    private val File.folder: String
        get() = parentFile?.name.orEmpty()

    /**
     * The app has one table of texts: with a name in two modules one text wins in both, and one that takes other
     * arguments crashes where it is shown.
     */
    @Test
    fun `modules do not give one name to different texts`() {
        val texts =
            File("..")
                .walk()
                .onEnter { directory -> directory.name !in setOf("build", ".git", ".gradle", "test") }
                .filter { file -> file.name.endsWith(".xml") && file.folder.startsWith("values") }
                .filter { file -> RESOURCES in file.invariantSeparatorsPath }
                .flatMap(::texts)
                .toList()

        val clashes = texts.groupBy { text -> text.name }.filterValues { same -> same.distinctBy { it.text }.size > 1 }

        assertTrue(texts.isNotEmpty())
        assertEquals(emptySet<String>(), clashes.keys)
    }

    private fun texts(file: File): Sequence<NamedText> {
        val nodes =
            DocumentBuilderFactory
                .newInstance()
                .newDocumentBuilder()
                .parse(file)
                .documentElement
                .childNodes

        return (0 until nodes.length)
            .asSequence()
            .mapNotNull { index -> nodes.item(index) as? Element }
            .filter { element -> element.tagName == "string" || element.tagName == "plurals" }
            .map { element ->
                NamedText(
                    name = "${file.folder}/${element.tagName}/${element.getAttribute("name")}",
                    text = element.textContent.trim(),
                )
            }
    }

    private data class NamedText(
        val name: String,
        val text: String,
    )
}
