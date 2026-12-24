package eu.kanade.tachiyomi.core.ui.cover

import okhttp3.Call
import okhttp3.Headers

/** How a source asks for its own pictures: the client it uses and the headers it sends. */
data class SourceCoverRequest(
    val callFactory: Call.Factory,
    val headers: Headers,
)
