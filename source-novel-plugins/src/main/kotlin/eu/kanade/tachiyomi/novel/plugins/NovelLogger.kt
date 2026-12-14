package eu.kanade.tachiyomi.novel.plugins

fun interface NovelLogger {
    fun log(
        pluginId: String,
        level: String,
        message: String,
    )
}
