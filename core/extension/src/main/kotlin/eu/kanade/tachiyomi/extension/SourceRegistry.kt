package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.source.Source
import java.util.concurrent.atomic.AtomicReference

/**
 * The sources the app can use, whatever their origin: APK extensions and LNReader plugins register the same
 * [Source]. Each owner (a package name, or `lnreader:<id>`) replaces its own sources and no other's.
 */
class SourceRegistry {
    private val snapshot = AtomicReference(Snapshot(emptyMap()))

    val sources: List<Source> get() = snapshot.get().sources

    fun get(id: Long): Source? = snapshot.get().byId[id]

    fun replace(
        owner: String,
        sources: List<Source>,
    ) {
        snapshot.updateAndGet { current -> Snapshot(current.owners + (owner to sources)) }
    }

    fun remove(owner: String) {
        snapshot.updateAndGet { current -> Snapshot(current.owners - owner) }
    }

    // The index is built once per change: a lookup runs for every library entry, a change only on install.
    private data class Snapshot(
        val owners: Map<String, List<Source>>,
    ) {
        val sources: List<Source> = owners.values.flatten()
        val byId: Map<Long, Source> = buildMap { sources.forEach { source -> putIfAbsent(source.id, source) } }
    }
}
