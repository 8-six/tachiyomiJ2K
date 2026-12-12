package eu.kanade.tachiyomi.data.preference

// 8SIX -->

/**
 * A user-ordered list where each entry can be turned on or off, stored in one string preference as
 * `a,!b,c` (`!` marks an entry that is off). Used for priorities with fallbacks, like title languages
 * or the trackers asked for details: the first entry that is on and has an answer wins.
 *
 * Entries the app no longer knows are dropped; entries added since the value was saved go at the end.
 * An empty value means the user never changed it, and [Defaults] decide.
 */
object OrderedSelection {
    private const val OFF = '!'

    class Item(
        val key: String,
        val enabled: Boolean,
    )

    /** The order and switches used before the user changes anything. */
    class Defaults(
        val order: List<String>,
        val enabled: Set<String>,
    )

    fun decode(
        value: String,
        all: List<String>,
        defaults: Defaults,
    ): List<Item> {
        val known = all.toSet()
        val saved =
            if (value.isBlank()) {
                (defaults.order + all).distinct().filter { it in known }.map { Item(it, it in defaults.enabled) }
            } else {
                value
                    .split(',')
                    .filter { it.isNotBlank() }
                    .map { if (it.startsWith(OFF)) Item(it.drop(1), false) else Item(it, true) }
                    .filter { it.key in known }
                    .distinctBy { it.key }
            }
        val missing = all.filter { key -> saved.none { it.key == key } }.map { Item(it, it in defaults.enabled && value.isBlank()) }
        return saved + missing
    }

    fun encode(items: List<Item>): String = items.joinToString(",") { if (it.enabled) it.key else "$OFF${it.key}" }

    /** The entries that are on, in order. */
    fun enabled(
        value: String,
        all: List<String>,
        defaults: Defaults,
    ): List<String> = decode(value, all, defaults).filter { it.enabled }.map { it.key }
}
// 8SIX <--
