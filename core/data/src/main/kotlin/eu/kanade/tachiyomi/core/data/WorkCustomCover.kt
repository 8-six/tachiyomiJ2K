package eu.kanade.tachiyomi.core.data

/** Immutable custom cover bytes with a size ceiling shared by the database check and backup decoder. */
class WorkCustomCover(
    bytes: ByteArray,
) {
    val bytes: ByteArray = bytes.copyOf()

    init {
        require(this.bytes.size <= MAX_BYTES) { "custom cover exceeds $MAX_BYTES bytes" }
    }

    override fun equals(other: Any?): Boolean = other is WorkCustomCover && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = bytes.contentHashCode()

    companion object {
        const val MAX_BYTES = 4 * 1024 * 1024
    }
}
