package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * A least recently used cache bounded by entry count and by a total weight, such as the characters laid out, so a few
 * long chapters cannot hold more memory than many short ones. The newest entry always stays, even past the weight.
 * Use it from one thread, the UI's.
 */
class NovelLayoutCache<K : Any, V : Any>(
    private val maxEntries: Int,
    private val maxWeight: Long,
    private val weightOf: (K) -> Long,
) {
    private val entries = LinkedHashMap<K, V>(maxEntries + 1, LOAD_FACTOR, true)

    var weight: Long = 0L
        private set

    val size: Int
        get() = entries.size

    private val isOverLimit: Boolean
        get() = entries.size > maxEntries || weight > maxWeight

    operator fun contains(key: K): Boolean = entries.containsKey(key)

    fun getOrPut(
        key: K,
        create: () -> V,
    ): V = entries[key] ?: create().also { value -> put(key = key, value = value) }

    fun put(
        key: K,
        value: V,
    ) {
        if (entries.remove(key) != null) weight -= weightOf(key)

        entries[key] = value
        weight += weightOf(key)
        trim()
    }

    fun clear() {
        entries.clear()
        weight = 0L
    }

    private fun trim() {
        val iterator = entries.keys.iterator()

        while (entries.size > 1 && isOverLimit && iterator.hasNext()) {
            val eldest = iterator.next()

            weight -= weightOf(eldest)
            iterator.remove()
        }
    }

    private companion object {
        const val LOAD_FACTOR = 0.75f
    }
}
