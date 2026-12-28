package eu.kanade.tachiyomi.motion

import eu.kanade.tachiyomi.core.domain.MediaKind

/** The same works from another site, for the pages that compare sources. */
internal class ExampleSecondSource : ExampleSource(id = ID, name = "Porto Scans", kind = MediaKind.MANGA) {
    companion object {
        const val ID = 9002L
    }
}
