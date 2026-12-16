package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.serialization.Serializable

@Serializable
data class LibraryRoute(
    val kind: MediaKind = MediaKind.MANGA,
) : NavKey
