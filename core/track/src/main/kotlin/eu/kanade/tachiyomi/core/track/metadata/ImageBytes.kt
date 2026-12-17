package eu.kanade.tachiyomi.core.track.metadata

// Readers of the integers in image headers, by byte offset. The caller checks that the bytes are there.

private const val BYTE_MASK = 0xFF
private const val SHIFT_1_BYTE = 8
private const val SHIFT_2_BYTES = 16
private const val SHIFT_3_BYTES = 24
private const val FOURCC_LENGTH = 4

internal fun ByteArray.uByteAt(index: Int): Int = this[index].toInt() and BYTE_MASK

internal fun ByteArray.beU16(index: Int): Int = uByteAt(index) shl SHIFT_1_BYTE or uByteAt(index + 1)

internal fun ByteArray.beU32(index: Int): Int = beU16(index) shl SHIFT_2_BYTES or beU16(index + 2)

internal fun ByteArray.leU16(index: Int): Int = uByteAt(index) or (uByteAt(index + 1) shl SHIFT_1_BYTE)

internal fun ByteArray.leU24(index: Int): Int = leU16(index) or (uByteAt(index + 2) shl SHIFT_2_BYTES)

internal fun ByteArray.leU32(index: Int): Int = leU24(index) or (uByteAt(index + FOURCC_LENGTH - 1) shl SHIFT_3_BYTES)

/** The four characters of a chunk or format tag at [offset]. */
internal fun ByteArray.fourCc(offset: Int): String =
    decodeToString(startIndex = offset, endIndex = offset + FOURCC_LENGTH)
