package eu.kanade.tachiyomi.core.ui.cover

/** The key covers are cached under, so a page shows the picture another one loaded at once, while it loads its own. */
fun coverCacheKey(model: Any?): String? = model?.let { "cover:${if (it is SourceCover) it.url else it}" }
