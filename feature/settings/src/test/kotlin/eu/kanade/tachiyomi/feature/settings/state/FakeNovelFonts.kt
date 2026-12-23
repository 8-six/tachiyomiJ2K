package eu.kanade.tachiyomi.feature.settings.state

/** Imported fonts kept in memory: only a ".ttf" imports, and a uri that ends in "throws" fails as a provider can. */
internal class FakeNovelFonts(
    vararg fonts: SettingsNovelFont,
) : SettingsNovelFonts {
    private val stored = fonts.toMutableList()

    override suspend fun fonts(): List<SettingsNovelFont> = stored.sortedBy { font -> font.label }

    override suspend fun import(uri: String): SettingsNovelFontImport {
        check(!uri.endsWith("throws")) { "unreadable" }

        return if (uri.endsWith(".ttf")) {
            val name = uri.substringAfterLast('/')
            val font = SettingsNovelFont(name = name, label = name.substringBeforeLast('.'))

            stored += font
            SettingsNovelFontImport(SettingsNovelFontStatus.IMPORTED, font)
        } else {
            SettingsNovelFontImport(SettingsNovelFontStatus.UNSUPPORTED_TYPE)
        }
    }

    override suspend fun delete(name: String): Boolean = stored.removeAll { font -> font.name == name }
}
