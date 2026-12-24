package eu.kanade.tachiyomi.core.ui.cover

import coil3.key.Keyer
import coil3.request.Options

internal class SourceCoverKeyer : Keyer<SourceCover> {
    override fun key(
        data: SourceCover,
        options: Options,
    ): String = data.url
}
