package eu.kanade.tachiyomi.source.local

internal object LocalLimits {
    private const val MIB = 1024 * 1024

    const val IMAGE_BYTES: Long = 64L * MIB

    const val TEXT_BYTES: Int = 16 * MIB

    const val PACKAGE_BYTES: Int = 8 * MIB

    const val METADATA_BYTES: Int = MIB

    const val ARCHIVE_ENTRIES: Int = 50_000
}
