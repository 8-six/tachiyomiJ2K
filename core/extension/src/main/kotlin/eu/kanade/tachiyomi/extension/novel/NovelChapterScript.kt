package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelLogger
import kotlinx.coroutines.CancellationException

/**
 * Runs a plugin's reader script (its customJS) on the chapter HTML the plugin returned. The script only tidies the
 * page, so a missing script returns the HTML as it is, and a failing one is logged and returns it too.
 */
class NovelChapterScript(
    private val script: suspend (pluginId: String) -> String?,
    private val transform: suspend (html: String, script: String) -> String,
    private val logger: NovelLogger,
) {
    suspend fun apply(
        pluginId: String,
        html: String,
    ): String {
        val code = script(pluginId)?.takeIf(String::isNotBlank)

        return if (code == null) html else transformOrOriginal(pluginId = pluginId, html = html, code = code)
    }

    @Suppress("TooGenericExceptionCaught") // The script is plugin code: QuickJS may surface any runtime exception.
    private suspend fun transformOrOriginal(
        pluginId: String,
        html: String,
        code: String,
    ): String =
        try {
            transform(html, code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.log(
                pluginId = pluginId,
                level = "w",
                message = "Reader script failed, showing the original chapter: ${e.message ?: e::class.simpleName}",
            )
            html
        }
}
