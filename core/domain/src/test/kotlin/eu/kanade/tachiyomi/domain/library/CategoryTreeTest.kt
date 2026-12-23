package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CategoryTreeTest {
    @Test
    fun `subcategories follow their parent and siblings keep their order`() {
        val tree = tree("Reading", "Later", "Weekly<Reading", "Daily<Reading")

        assertEquals(listOf("Reading 0", "Weekly 1", "Daily 1", "Later 0"), tree)
    }

    @Test
    fun `deep nesting keeps every level under its parent`() {
        val tree = tree("e<d", "d<c", "c<b", "b<a", "a", "z", "f<e")

        assertEquals(listOf("a 0", "b 1", "c 2", "d 3", "e 4", "f 5", "z 0"), tree)
    }

    @Test
    fun `a missing parent and a self parent count as none`() {
        val tree = tree("a<gone", "b<b", "c<a")

        assertEquals(listOf("a 0", "c 1", "b 0"), tree)
    }

    @Test
    fun `categories in a cycle are kept after the others`() {
        val tree = tree("a<b", "b<a", "c")

        assertEquals(listOf("c 0", "a 0", "b 1"), tree)
    }

    // "name<parent" or "name".
    private fun tree(vararg categories: String): List<String> =
        categoryTree(
            items = categories.toList(),
            name = { entry -> entry.substringBefore('<') },
            parentName = { entry -> entry.substringAfter('<', "").ifEmpty { null } },
        ).map { node -> "${node.item.substringBefore('<')} ${node.depth}" }
}
