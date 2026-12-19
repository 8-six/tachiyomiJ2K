package eu.kanade.tachiyomi.core.ui.cover

import coil3.key.Keyer
import coil3.request.Options

internal class CustomCoverKeyer : Keyer<CustomCover> {
    override fun key(
        data: CustomCover,
        options: Options,
    ): String = "custom_cover:${data.key.sourceId}:${data.key.path}:${data.revision}"
}
