package eu.kanade.tachiyomi.core.preferences

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MappedPreference<T, S>(
    private val source: Preference<S>,
    private val defaultValue: T,
    private val serializer: (T) -> S,
    private val deserializer: (S) -> T,
) : Preference<T> {
    override fun key(): String = source.key()

    override fun get(): T = deserializer(source.get())

    override fun set(value: T) {
        source.set(serializer(value))
    }

    override fun isSet(): Boolean = source.isSet()

    override fun delete() {
        source.delete()
    }

    override fun defaultValue(): T = defaultValue

    override fun changes(): Flow<T> = source.changes().map(deserializer).distinctUntilChanged()
}
