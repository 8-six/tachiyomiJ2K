package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The work whose menu asked for something, and what it asked for. */
@Stable
internal class LibraryWorkTarget {
    var key by mutableStateOf<WorkKey?>(null)
        private set
    var sheet by mutableStateOf(LibraryWorkSheet.CATEGORIES)
        private set

    fun open(
        key: WorkKey,
        sheet: LibraryWorkSheet,
    ) {
        this.key = key
        this.sheet = sheet
    }

    fun close() {
        key = null
    }
}
