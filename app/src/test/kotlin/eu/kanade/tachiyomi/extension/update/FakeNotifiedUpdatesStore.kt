package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey

class FakeNotifiedUpdatesStore(
    var keys: Set<ExtensionUpdateCheckKey> = emptySet(),
) : NotifiedUpdatesStore {
    var writes = 0
        private set

    override suspend fun read(): Set<ExtensionUpdateCheckKey> = keys

    override suspend fun write(keys: Set<ExtensionUpdateCheckKey>) {
        this.keys = keys
        writes++
    }
}
