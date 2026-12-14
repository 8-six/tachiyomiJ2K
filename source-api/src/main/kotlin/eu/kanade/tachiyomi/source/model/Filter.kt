@file:Suppress(
    "AbstractClassCanBeConcreteClass",
    "BooleanPropertyNaming",
) // Abstract filter bases and the ascending flag are part of the extension API.

package eu.kanade.tachiyomi.source.model

sealed class Filter<T>(
    val name: String,
    var state: T,
) {
    open class Header(
        name: String,
    ) : Filter<Any>(name, 0)

    open class Separator(
        name: String = "",
    ) : Filter<Any>(name, 0)

    abstract class Select<V>(
        name: String,
        val values: Array<V>,
        state: Int = 0,
    ) : Filter<Int>(name, state)

    abstract class Text(
        name: String,
        state: String = "",
    ) : Filter<String>(name, state)

    abstract class CheckBox(
        name: String,
        state: Boolean = false,
    ) : Filter<Boolean>(name, state)

    abstract class TriState(
        name: String,
        state: Int = STATE_IGNORE,
    ) : Filter<Int>(name, state) {
        fun isIgnored(): Boolean = state == STATE_IGNORE

        fun isIncluded(): Boolean = state == STATE_INCLUDE

        fun isExcluded(): Boolean = state == STATE_EXCLUDE

        companion object {
            const val STATE_IGNORE = 0
            const val STATE_INCLUDE = 1
            const val STATE_EXCLUDE = 2
        }
    }

    abstract class Group<V>(
        name: String,
        state: List<V>,
    ) : Filter<List<V>>(name, state)

    abstract class Sort(
        name: String,
        val values: Array<String>,
        state: Selection? = null,
    ) : Filter<Sort.Selection?>(name, state) {
        data class Selection(
            val index: Int,
            val ascending: Boolean,
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Filter<*>) return false

        return name == other.name && state == other.state
    }

    override fun hashCode(): Int {
        val hash = name.hashCode()

        return HASH_MULTIPLIER * hash + (state?.hashCode() ?: 0)
    }

    private companion object {
        const val HASH_MULTIPLIER = 31
    }
}
