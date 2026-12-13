package eu.kanade.tachiyomi.ui.library

import android.os.Bundle
import eu.kanade.tachiyomi.data.database.models.ContentType

// 8SIX -->

/** The Novels tab: the library of novels, with their own categories. */
class NovelLibraryController(
    bundle: Bundle? = null,
) : LibraryController(bundle) {
    override val contentType: Int get() = ContentType.NOVEL
}
// 8SIX <--
