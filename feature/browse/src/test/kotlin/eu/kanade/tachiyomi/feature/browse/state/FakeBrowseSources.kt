package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.BrowseSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import java.util.concurrent.atomic.AtomicInteger

/** Sources from a state the test sets; [failures] first loads throw, as a broken extension would. */
internal class FakeBrowseSources(
    initial: List<BrowseSource>,
    private val packages: Map<Long, String> = emptyMap(),
    failures: Int = 0,
) : BrowseSources {
    val list = MutableStateFlow(initial)

    private val remainingFailures = AtomicInteger(failures)

    override val sources: Flow<List<BrowseSource>> =
        flow {
            if (remainingFailures.getAndUpdate { left -> maxOf(a = 0, b = left - 1) } > 0) {
                error("Extension failed to load")
            }

            list.collect { emit(it) }
        }

    override fun packageOf(sourceId: Long): String? = packages[sourceId]
}
