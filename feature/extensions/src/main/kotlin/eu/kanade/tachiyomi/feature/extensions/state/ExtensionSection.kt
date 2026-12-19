package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** A group of J2K's extension list: pending updates, installed ones, then the available ones of each language. */
@Immutable
sealed interface ExtensionSection {
    val items: List<ExtensionInfo>

    /** The list key of the group header. */
    val key: String

    @Immutable
    data class Updates(
        override val items: List<ExtensionInfo>,
    ) : ExtensionSection {
        override val key: String get() = "updates"
    }

    /** Installed and obsolete extensions in [order], then the untrusted ones by name. */
    @Immutable
    data class Installed(
        override val items: List<ExtensionInfo>,
        val order: InstalledOrder,
    ) : ExtensionSection {
        override val key: String get() = "installed"
    }

    @Immutable
    data class Available(
        val lang: String,
        override val items: List<ExtensionInfo>,
    ) : ExtensionSection {
        override val key: String get() = "available:$lang"
    }
}
