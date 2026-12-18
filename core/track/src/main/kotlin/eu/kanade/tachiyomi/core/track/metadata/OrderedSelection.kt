package eu.kanade.tachiyomi.core.track.metadata

/**
 * J2K's ordered list where each entry can be turned off, stored in one string preference as `a,!b,c` (`!` marks an
 * entry that is off). Used for priorities with fallbacks, like title languages or the trackers asked for details:
 * the first entry that is on and has an answer wins.
 *
 * Entries the app no longer knows are dropped; entries added since the value was saved go at the end. An empty value
 * means the user never changed it, and [Defaults] decide.
 */
object OrderedSelection {
    private const val OFF = '!'

    data class Item(
        val key: String,
        val isEnabled: Boolean,
    )

    /** The order and switches used before the user changes anything. */
    data class Defaults(
        val order: List<String>,
        val enabled: Set<String>,
    )

    fun decode(
        value: String,
        all: List<String>,
        defaults: Defaults,
    ): List<Item> {
        val known = all.toSet()
        val isUnchanged = value.isBlank()
        val saved =
            if (isUnchanged) {
                (defaults.order + all)
                    .asSequence()
                    .distinct()
                    .filter { it in known }
                    .map { Item(it, it in defaults.enabled) }
                    .toList()
            } else {
                value
                    .splitToSequence(',')
                    .filter { it.isNotBlank() }
                    .map { entry -> if (entry.startsWith(OFF)) Item(entry.drop(1), false) else Item(entry, true) }
                    .filter { it.key in known }
                    .distinctBy { it.key }
                    .toList()
            }

        // J2K's sync used an entry the saved value doesn't name yet, while its sheet showed it off; both follow the
        // defaults here, so what the sheet shows is what is used.
        val missing = all.filter { key -> saved.none { it.key == key } }.map { Item(it, it in defaults.enabled) }

        return saved + missing
    }

    fun encode(items: List<Item>): String = items.joinToString(",") { if (it.isEnabled) it.key else "$OFF${it.key}" }
}
