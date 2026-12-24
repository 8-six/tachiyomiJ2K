package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStoreOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.ui.cover.SharedCoverPage

/** A tab's page in [KeptTabs]. The display's entry for it is only an empty place that tells it when to show. */
@Stable
internal class KeptTab(
    entry: NavEntry<NavKey>,
    scope: AnimatedVisibilityScope,
    motion: PageMotionState,
    val viewModels: ViewModelStoreOwner,
) {
    val key: Any = entry.contentKey

    val coverPage = SharedCoverPage(scope = scope, dragSpec = motion::dragSpec)

    /** The newest entry of the page: a mode of Recents is another entry with the same key. */
    var entry by mutableStateOf(entry)
        private set

    /**
     * The lifecycle of the entry's place, or created while another page covers the tab. A place that is new or gone
     * is below that, and a page taken down so far could not come up again: its observers would be destroyed.
     */
    var lifecycle by mutableStateOf(Lifecycle.State.CREATED)
        private set

    val isShown: Boolean
        get() = coverPage.scope != null

    fun show(
        entry: NavEntry<NavKey>,
        scope: AnimatedVisibilityScope,
        lifecycle: Lifecycle.State,
    ) {
        this.entry = entry
        this.lifecycle = lifecycle.coerceAtLeast(Lifecycle.State.CREATED)
        coverPage.scope = scope
    }

    /** The place in [scope] is gone. One that has already come back in another scope stays. */
    fun cover(scope: AnimatedVisibilityScope) {
        if (coverPage.scope !== scope) return

        coverPage.scope = null
        lifecycle = Lifecycle.State.CREATED
    }
}
