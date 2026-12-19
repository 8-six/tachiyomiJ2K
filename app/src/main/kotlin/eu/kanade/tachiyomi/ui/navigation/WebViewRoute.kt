package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's WebViewActivity: [url] with the headers of [sourceId]'s source, when the page belongs to one. */
@Serializable
data class WebViewRoute(
    val url: String,
    val sourceId: Long? = null,
    val title: String = "",
) : NavKey
