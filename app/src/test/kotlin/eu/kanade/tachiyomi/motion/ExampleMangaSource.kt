package eu.kanade.tachiyomi.motion

import eu.kanade.tachiyomi.core.domain.MediaKind

internal class ExampleMangaSource : ExampleSource(id = ID, name = "Cais Mangá", kind = MediaKind.MANGA) {
    companion object {
        const val ID = 9001L
    }
}
