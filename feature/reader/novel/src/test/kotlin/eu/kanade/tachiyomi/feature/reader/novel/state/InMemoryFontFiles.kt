package eu.kanade.tachiyomi.feature.reader.novel.state

/** Imported fonts kept in memory; an import of a name in [failures] fails with its problem. */
internal class InMemoryFontFiles(
    fonts: List<NovelImportedFont> = emptyList(),
    private val failures: Map<String, NovelFontProblem> = emptyMap(),
) : NovelFontFiles {
    private val stored = fonts.toMutableList()

    override fun fonts(): List<NovelImportedFont> = stored.sortedBy { font -> font.displayName.lowercase() }

    override fun import(uri: String): NovelFontImport {
        val name = uri.substringAfterLast('/')
        val problem = failures[name]

        return if (problem != null) {
            NovelFontImport.Failed(problem)
        } else {
            val font = NovelImportedFont(name = name, path = "/fonts/$name")

            stored.removeAll { existing -> existing.name == name }
            stored += font
            NovelFontImport.Imported(font)
        }
    }

    override fun delete(name: String): Boolean = stored.removeAll { font -> font.name == name }
}
