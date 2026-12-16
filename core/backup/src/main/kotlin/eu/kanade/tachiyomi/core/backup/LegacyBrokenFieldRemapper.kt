package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.SerializationException
import java.io.ByteArrayOutputStream

/**
 * J2K's legacy broken messages use field number 0, which kotlinx ProtoBuf rejects before decoding.
 * Rewrites those nested messages to the positive field numbers used by [LegacyBrokenSource] and
 * [LegacyBrokenHistory] while preserving every other top-level and work field byte for byte.
 */
@Suppress("TooManyFunctions") // Wire scanning and field remapping stay together to share one parser.
internal object LegacyBrokenFieldRemapper {
    private const val BROKEN_SOURCES_FIELD = 100
    private const val BROKEN_HISTORY_FIELD = 102
    private const val WORK_FIELD = 1
    private const val LEGACY_NAME_OR_URL_FIELD = 0
    private const val NAME_OR_URL_FIELD = 1
    private const val LEGACY_SOURCE_ID_FIELD = 1
    private const val SOURCE_ID_FIELD = 2
    private const val LEGACY_HISTORY_LAST_READ_FIELD = 1
    private const val LEGACY_HISTORY_READ_DURATION_FIELD = 2
    private const val HISTORY_LAST_READ_FIELD = 2
    private const val HISTORY_READ_DURATION_FIELD = 3
    private const val WIRE_VARINT = 0
    private const val WIRE_FIXED64 = 1
    private const val WIRE_LENGTH = 2
    private const val WIRE_FIXED32 = 5
    private const val WIRE_TYPE_MASK = 7
    private const val FIELD_SHIFT = 3
    private const val FIXED64_BYTES = 8
    private const val FIXED32_BYTES = 4
    private const val MAX_VARINT_SHIFT = 64
    private const val BYTE_MASK = 0xFF
    private const val VARINT_VALUE_MASK = 0x7F
    private const val VARINT_CONTINUATION = 0x80
    private const val VARINT_BITS = 7

    fun remap(payload: ByteArray): ByteArray {
        val output = ByteArrayOutputStream(payload.size)
        var index = 0

        while (index < payload.size) {
            val field = readField(payload, index)

            when {
                field.number == BROKEN_SOURCES_FIELD && field.wireType == WIRE_LENGTH -> {
                    val remapped = remapBrokenSource(fieldValue(bytes = payload, field = field))

                    writeField(
                        output = output,
                        number = field.number,
                        wireType = field.wireType,
                        value = remapped,
                    )
                }

                field.number == WORK_FIELD && field.wireType == WIRE_LENGTH -> {
                    val remapped = remapWork(fieldValue(bytes = payload, field = field))

                    writeField(
                        output = output,
                        number = field.number,
                        wireType = field.wireType,
                        value = remapped,
                    )
                }

                else -> {
                    output.write(payload, field.start, field.valueEnd - field.start)
                }
            }

            index = field.valueEnd
        }

        return output.toByteArray()
    }

    private fun remapWork(workBytes: ByteArray): ByteArray {
        val output = ByteArrayOutputStream(workBytes.size)
        var index = 0

        while (index < workBytes.size) {
            val field = readField(workBytes, index)

            if (field.number == BROKEN_HISTORY_FIELD && field.wireType == WIRE_LENGTH) {
                val remapped = remapBrokenHistory(fieldValue(bytes = workBytes, field = field))

                writeField(
                    output = output,
                    number = field.number,
                    wireType = field.wireType,
                    value = remapped,
                )
            } else {
                output.write(workBytes, field.start, field.valueEnd - field.start)
            }

            index = field.valueEnd
        }

        return output.toByteArray()
    }

    private fun remapBrokenSource(message: ByteArray): ByteArray {
        val output = ByteArrayOutputStream(message.size)

        for (field in parseFields(message)) {
            val mappedNumber = mappedBrokenSourceFieldNumber(field)

            if (mappedNumber > 0) {
                writeField(
                    output = output,
                    number = mappedNumber,
                    wireType = field.wireType,
                    value = fieldValue(bytes = message, field = field),
                )
            }
        }

        return output.toByteArray()
    }

    private fun mappedBrokenSourceFieldNumber(field: WireField): Int =
        when {
            field.number == LEGACY_NAME_OR_URL_FIELD && field.wireType == WIRE_LENGTH -> NAME_OR_URL_FIELD
            field.number == LEGACY_SOURCE_ID_FIELD && field.wireType == WIRE_LENGTH -> NAME_OR_URL_FIELD
            field.number == LEGACY_SOURCE_ID_FIELD && field.wireType == WIRE_VARINT -> SOURCE_ID_FIELD
            field.number == SOURCE_ID_FIELD && field.wireType == WIRE_VARINT -> SOURCE_ID_FIELD
            field.number > 0 -> field.number
            else -> 0
        }

    private fun remapBrokenHistory(message: ByteArray): ByteArray {
        val fields = parseFields(message)
        val hasLegacyVarintNumbers = hasLegacyHistoryVarintNumbers(fields)
        val output = ByteArrayOutputStream(message.size)

        for (field in fields) {
            val mappedNumber = mappedBrokenHistoryFieldNumber(field = field, hasLegacyVarints = hasLegacyVarintNumbers)

            if (mappedNumber > 0) {
                writeField(
                    output = output,
                    number = mappedNumber,
                    wireType = field.wireType,
                    value = fieldValue(bytes = message, field = field),
                )
            }
        }

        return output.toByteArray()
    }

    private fun hasLegacyHistoryVarintNumbers(fields: List<WireField>): Boolean =
        fields.any { field ->
            field.number == LEGACY_NAME_OR_URL_FIELD && field.wireType == WIRE_LENGTH
        } ||
            fields.any { field ->
                field.number == LEGACY_HISTORY_LAST_READ_FIELD && field.wireType == WIRE_VARINT
            }

    private fun mappedBrokenHistoryFieldNumber(
        field: WireField,
        hasLegacyVarints: Boolean,
    ): Int =
        when {
            field.number == LEGACY_NAME_OR_URL_FIELD && field.wireType == WIRE_LENGTH -> NAME_OR_URL_FIELD

            field.number == NAME_OR_URL_FIELD && field.wireType == WIRE_LENGTH -> NAME_OR_URL_FIELD

            hasLegacyVarints &&
                field.number == LEGACY_HISTORY_LAST_READ_FIELD &&
                field.wireType == WIRE_VARINT -> HISTORY_LAST_READ_FIELD

            hasLegacyVarints &&
                field.number == LEGACY_HISTORY_READ_DURATION_FIELD &&
                field.wireType == WIRE_VARINT -> HISTORY_READ_DURATION_FIELD

            field.number > 0 -> field.number

            else -> 0
        }

    private fun fieldValue(
        bytes: ByteArray,
        field: WireField,
    ): ByteArray = bytes.copyOfRange(fromIndex = field.valueStart, toIndex = field.valueEnd)

    private fun parseFields(bytes: ByteArray): List<WireField> {
        val fields = mutableListOf<WireField>()
        var index = 0

        while (index < bytes.size) {
            val field = readField(bytes, index)

            fields += field
            index = field.valueEnd
        }

        return fields
    }

    private fun readField(
        bytes: ByteArray,
        start: Int,
    ): WireField {
        val tag = readVarint(bytes = bytes, start = start)
        val wireType = (tag.value and WIRE_TYPE_MASK.toLong()).toInt()
        val number = (tag.value ushr FIELD_SHIFT).toInt()
        val afterTag = tag.nextIndex
        val (valueStart, valueEnd) =
            when (wireType) {
                WIRE_VARINT -> {
                    val value = readVarint(bytes = bytes, start = afterTag)

                    afterTag to value.nextIndex
                }

                WIRE_FIXED64 -> {
                    afterTag to fixedEnd(bytes = bytes, start = afterTag, size = FIXED64_BYTES)
                }

                WIRE_LENGTH -> {
                    val length = readVarint(bytes = bytes, start = afterTag)
                    val lengthValue = length.value

                    if (lengthValue < 0 || lengthValue > bytes.size - length.nextIndex) {
                        throw SerializationException("Invalid protobuf length $lengthValue")
                    }

                    val valueEnd = length.nextIndex + lengthValue.toInt()

                    length.nextIndex to valueEnd
                }

                WIRE_FIXED32 -> {
                    afterTag to fixedEnd(bytes = bytes, start = afterTag, size = FIXED32_BYTES)
                }

                else -> {
                    throw SerializationException("Unsupported protobuf wire type $wireType")
                }
            }

        return WireField(
            number = number,
            wireType = wireType,
            start = start,
            valueStart = valueStart,
            valueEnd = valueEnd,
        )
    }

    private fun fixedEnd(
        bytes: ByteArray,
        start: Int,
        size: Int,
    ): Int {
        if (size > bytes.size - start) {
            throw SerializationException("Truncated protobuf fixed value")
        }

        return start + size
    }

    private fun readVarint(
        bytes: ByteArray,
        start: Int,
    ): Varint {
        var result = 0L
        var shift = 0
        var index = start

        while (true) {
            if (index >= bytes.size) {
                throw SerializationException("Truncated protobuf varint")
            }

            val byte = bytes[index].toInt() and BYTE_MASK

            index += 1
            result = result or ((byte and VARINT_VALUE_MASK).toLong() shl shift)

            if (byte and VARINT_CONTINUATION == 0) {
                return Varint(value = result, nextIndex = index)
            }

            shift += VARINT_BITS

            if (shift >= MAX_VARINT_SHIFT) {
                throw SerializationException("Protobuf varint is too long")
            }
        }
    }

    private fun writeField(
        output: ByteArrayOutputStream,
        number: Int,
        wireType: Int,
        value: ByteArray,
    ) {
        writeVarint(output, (number shl FIELD_SHIFT).or(wireType).toLong())

        if (wireType == WIRE_LENGTH) {
            writeVarint(output, value.size.toLong())
        }

        output.write(value)
    }

    private fun writeVarint(
        output: ByteArrayOutputStream,
        value: Long,
    ) {
        var remaining = value

        while (true) {
            if (remaining and VARINT_VALUE_MASK.toLong().inv() == 0L) {
                output.write(remaining.toInt())

                return
            }

            output.write(
                remaining
                    .and(VARINT_VALUE_MASK.toLong())
                    .or(VARINT_CONTINUATION.toLong())
                    .toInt(),
            )
            remaining = remaining ushr VARINT_BITS
        }
    }

    private data class Varint(
        val value: Long,
        val nextIndex: Int,
    )

    private data class WireField(
        val number: Int,
        val wireType: Int,
        val start: Int,
        val valueStart: Int,
        val valueEnd: Int,
    )
}
