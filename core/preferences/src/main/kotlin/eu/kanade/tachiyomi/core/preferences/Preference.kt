package eu.kanade.tachiyomi.core.preferences

import kotlinx.coroutines.flow.Flow

interface Preference<T> {
    val isPrivate: Boolean
        get() = isPrivate(key())

    fun key(): String

    fun get(): T

    fun set(value: T)

    fun isSet(): Boolean

    fun delete()

    fun defaultValue(): T

    fun changes(): Flow<T>

    companion object {
        private const val PRIVATE_PREFIX = "__PRIVATE_"

        fun isPrivate(key: String): Boolean = key.startsWith(PRIVATE_PREFIX)

        fun privateKey(key: String): String = "$PRIVATE_PREFIX$key"
    }
}

inline fun <reified T, R : T> Preference<T>.getAndSet(crossinline block: (T) -> R) {
    set(block(get()))
}

operator fun <T> Preference<Set<T>>.plusAssign(item: T) {
    set(get() + item)
}

operator fun <T> Preference<Set<T>>.plusAssign(item: Collection<T>) {
    set(get() + item)
}

operator fun <T> Preference<Set<T>>.minusAssign(item: T) {
    set(get() - item)
}

operator fun <T> Preference<Set<T>>.minusAssign(item: Collection<T>) {
    set(get() - item)
}

fun Preference<Boolean>.toggle(): Boolean {
    set(!get())

    return get()
}
