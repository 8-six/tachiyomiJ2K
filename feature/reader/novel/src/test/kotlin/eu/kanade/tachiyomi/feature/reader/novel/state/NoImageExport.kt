package eu.kanade.tachiyomi.feature.reader.novel.state

/** Every export fails: a test that needs one passes its own. */
internal object NoImageExport : NovelImageExport {
    override suspend fun save(
        source: String,
        workTitle: String,
    ): Boolean = false

    override suspend fun share(
        source: String,
        workTitle: String,
    ): String? = null
}
