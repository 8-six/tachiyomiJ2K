package eu.kanade.tachiyomi.core.data.legacy

class LegacyRow(
    values: Map<String, LegacyValue>,
) {
    private val values: Map<String, LegacyValue> = values.mapKeys { (name, _) -> name.lowercase() }
    private var table: String = "legacy row"

    internal fun withTable(name: String): LegacyRow {
        table = name

        return this
    }

    internal fun requireLong(column: String): Long {
        val value = requireValue(column)

        return if (value is LegacyValue.IntegerValue) {
            value.value
        } else {
            invalid(column, "must be an integer")
        }
    }

    internal fun optionalLong(column: String): Long? {
        val value = optionalValue(column)

        return when (value) {
            null -> null

            is LegacyValue.IntegerValue -> value.value

            LegacyValue.Null,
            is LegacyValue.RealValue,
            is LegacyValue.TextValue,
            LegacyValue.Blob,
            -> invalid(column, "must be an integer or NULL")
        }
    }

    internal fun requireInt(column: String): Int {
        val value = requireLong(column)

        if (value !in Int.MIN_VALUE..Int.MAX_VALUE) {
            invalid(column, "is outside the integer range")
        }

        return value.toInt()
    }

    internal fun requireBoolean(column: String): Boolean = requireLong(column) == 1L

    internal fun requireDouble(column: String): Double =
        when (val value = requireValue(column)) {
            is LegacyValue.RealValue -> value.value

            is LegacyValue.IntegerValue -> value.value.toDouble()

            LegacyValue.Null,
            is LegacyValue.TextValue,
            LegacyValue.Blob,
            -> invalid(column, "must be a number")
        }

    internal fun requireText(column: String): String {
        val value = requireValue(column)

        return if (value is LegacyValue.TextValue) {
            value.value
        } else {
            invalid(column, "must be text")
        }
    }

    internal fun optionalText(column: String): String? {
        val value = optionalValue(column)

        return when (value) {
            null -> null

            is LegacyValue.TextValue -> value.value

            LegacyValue.Null,
            is LegacyValue.IntegerValue,
            is LegacyValue.RealValue,
            LegacyValue.Blob,
            -> invalid(column, "must be text or NULL")
        }
    }

    private fun requireValue(column: String): LegacyValue {
        val value = values[column.lowercase()] ?: invalid(column, "is missing")

        if (value is LegacyValue.Null) {
            invalid(column, "is NULL")
        }

        return value
    }

    private fun optionalValue(column: String): LegacyValue? {
        val value = values[column.lowercase()] ?: invalid(column, "is missing")

        return value.takeUnless { it is LegacyValue.Null }
    }

    private fun invalid(
        column: String,
        detail: String,
    ): Nothing =
        throw LegacyDatabaseException(
            LegacyImportError.InvalidData("$table.$column $detail"),
        )
}
