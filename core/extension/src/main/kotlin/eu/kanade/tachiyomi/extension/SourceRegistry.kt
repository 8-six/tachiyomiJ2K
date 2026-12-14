package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.source.Source
import java.util.concurrent.atomic.AtomicReference

/**
 * The sources the app can use, whatever their origin: APK extensions and LNReader plugins register the same
 * [Source]. Each owner (a package name, or `lnreader:<id>`) replaces its own sources and no other's.
 */
class SourceRegistry {
    private val owners = AtomicReference<Map<String, List<Source>>>(emptyMap())

    val sources: List<Source> get() = owners.get().values.flatten()

    fun get(id: Long): Source? = sources.firstOrNull { it.id == id }

    fun replace(
        owner: String,
        sources: List<Source>,
    ) {
        owners.updateAndGet { current -> current + (owner to sources) }
    }

    fun remove(owner: String) {
        owners.updateAndGet { current -> current - owner }
    }
}
