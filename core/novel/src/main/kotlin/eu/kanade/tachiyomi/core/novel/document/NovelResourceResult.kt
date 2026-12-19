package eu.kanade.tachiyomi.core.novel.document

import okhttp3.Headers

sealed interface NovelResourceResult {
    data class Reference(
        val uri: String,
        val headers: Headers? = null,
    ) : NovelResourceResult

    data object Missing : NovelResourceResult
}
