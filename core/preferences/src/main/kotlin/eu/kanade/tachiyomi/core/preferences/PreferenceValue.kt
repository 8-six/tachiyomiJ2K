package eu.kanade.tachiyomi.core.preferences

sealed interface PreferenceValue {
    @Suppress("BooleanPropertyNaming") // Every variant carries its payload in `value`.
    data class BooleanValue(
        val value: Boolean,
    ) : PreferenceValue

    data class IntValue(
        val value: Int,
    ) : PreferenceValue

    data class LongValue(
        val value: Long,
    ) : PreferenceValue

    data class FloatValue(
        val value: Float,
    ) : PreferenceValue

    data class StringValue(
        val value: String,
    ) : PreferenceValue

    data class StringSetValue(
        val value: Set<String>,
    ) : PreferenceValue

    companion object {
        fun from(raw: Any?): PreferenceValue? =
            when (raw) {
                is Boolean -> {
                    BooleanValue(raw)
                }

                is Int -> {
                    IntValue(raw)
                }

                is Long -> {
                    LongValue(raw)
                }

                is Float -> {
                    FloatValue(raw)
                }

                is String -> {
                    StringValue(raw)
                }

                is Set<*> -> {
                    raw
                        .filterIsInstance<String>()
                        .takeIf { it.size == raw.size }
                        ?.let { StringSetValue(it.toSet()) }
                }

                else -> {
                    null
                }
            }
    }
}
